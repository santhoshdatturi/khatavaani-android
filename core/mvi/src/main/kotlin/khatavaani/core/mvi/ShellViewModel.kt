package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.model.AppCapabilities
import khatavaani.core.model.AppMode
import khatavaani.core.model.AuthStatus
import khatavaani.core.model.ShopPreferences
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ShellState(
  val isLoading: Boolean = true,
  val activeMode: AppMode = AppMode.CLOUD,
  val capabilities: AppCapabilities? = null,
  val preferences: ShopPreferences = ShopPreferences(),
  val authStatus: AuthStatus = AuthStatus.Unauthenticated,
) : UiState {
  val isOnboarded: Boolean
    get() = preferences.isOnboarded
}

sealed interface ShellIntent : UiIntent {
  data class SwitchMode(val mode: AppMode) : ShellIntent
}

sealed interface ShellEffect : UiEffect

@HiltViewModel
class ShellViewModel @Inject constructor(
  private val appModeRepository: AppModeRepository,
  private val capabilitiesProvider: CapabilitiesProvider,
  private val settingsRepository: SettingsRepository,
  private val authSessionRepository: AuthSessionRepository,
) : MVIViewModel<ShellState, ShellIntent, ShellEffect>(ShellState()) {

  init {
    combine(
      appModeRepository.activeMode,
      settingsRepository.observePreferences(),
      authSessionRepository.observeAuthStatus(),
    ) { mode, prefs, auth ->
      Triple(mode, prefs, auth)
    }
      .onEach { (mode, prefs, auth) ->
        setState {
          copy(
            isLoading = false,
            activeMode = mode,
            capabilities = capabilitiesProvider.getCapabilities(),
            preferences = prefs,
            authStatus = auth,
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
