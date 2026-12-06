package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.model.AppCapabilities
import khatavaani.core.model.AppError
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.AuthStatus
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.SupportedLanguage
import khatavaani.core.model.UpiValidator
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class SettingsState(
  val activeMode: AppMode = AppMode.CLOUD,
  val capabilities: AppCapabilities? = null,
  val authStatus: AuthStatus = AuthStatus.Unauthenticated,
  val preferences: ShopPreferences = ShopPreferences(),
  val shopNameInput: String = "",
  val upiIdInput: String = "",
  val selectedLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
  val voiceConsent: Boolean = false,
  val geminiApiKeyInput: String = "",
  val isSaving: Boolean = false,
  val isSigningOut: Boolean = false,
  val upiError: Boolean = false,
  val error: AppError? = null,
  val toastMessage: String? = null,
  val isToastError: Boolean = false,
) : UiState

sealed interface SettingsIntent : UiIntent {
  data class SwitchMode(val mode: AppMode) : SettingsIntent
  data object ConfirmSwitchMode : SettingsIntent
  data class SelectLanguage(val language: SupportedLanguage) : SettingsIntent
  data class UpdateShopName(val value: String) : SettingsIntent
  data class UpdateUpiId(val value: String) : SettingsIntent
  data class ToggleVoiceConsent(val consented: Boolean) : SettingsIntent
  data class UpdateGeminiApiKey(val value: String) : SettingsIntent
  data object SaveGeminiApiKey : SettingsIntent
  data object SavePreferences : SettingsIntent
  data object SignOut : SettingsIntent
  data object Refresh : SettingsIntent
  data object DismissError : SettingsIntent
  data object DismissToast : SettingsIntent
}

sealed interface SettingsEffect : UiEffect {
  data object SignedOut : SettingsEffect
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val appModeRepository: AppModeRepository,
  private val capabilitiesProvider: CapabilitiesProvider,
  private val settingsRepository: SettingsRepository,
  private val authSessionRepository: AuthSessionRepository,
) : MVIViewModel<SettingsState, SettingsIntent, SettingsEffect>(SettingsState()) {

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
            activeMode = mode,
            capabilities = capabilitiesProvider.getCapabilities(),
            preferences = prefs,
            authStatus = auth,
            shopNameInput = prefs.shopName.orEmpty(),
            upiIdInput = prefs.upiId.orEmpty(),
            selectedLanguage = prefs.preferredLanguage,
            voiceConsent = prefs.voiceConsent,
          )
        }
      }
      .launchIn(viewModelScope)
  }

  override fun onIntent(intent: SettingsIntent) {
    when (intent) {
      is SettingsIntent.SwitchMode -> {
        viewModelScope.launch {
          appModeRepository.setMode(intent.mode)
          setState { copy(error = null, toastMessage = null) }
        }
      }
      is SettingsIntent.ConfirmSwitchMode -> {
        viewModelScope.launch {
          setState { copy(isSaving = true, error = null) }
          authSessionRepository.signOut()
          settingsRepository.clearAll()
          setState { copy(isSaving = false) }
        }
      }
      is SettingsIntent.SelectLanguage -> {
        setState { copy(selectedLanguage = intent.language, error = null) }
      }
      is SettingsIntent.UpdateShopName -> {
        setState { copy(shopNameInput = intent.value, error = null) }
      }
      is SettingsIntent.UpdateUpiId -> {
        setState { copy(upiIdInput = intent.value, upiError = false, error = null) }
      }
      is SettingsIntent.ToggleVoiceConsent -> {
        setState { copy(voiceConsent = intent.consented, error = null) }
      }
      is SettingsIntent.UpdateGeminiApiKey -> {
        setState { copy(geminiApiKeyInput = intent.value, error = null) }
      }
      is SettingsIntent.SaveGeminiApiKey -> saveGeminiApiKey()
      is SettingsIntent.SavePreferences -> savePreferences()
      is SettingsIntent.SignOut -> signOut()
      is SettingsIntent.Refresh -> refresh()
      is SettingsIntent.DismissError -> setState { copy(error = null) }
      is SettingsIntent.DismissToast -> setState { copy(toastMessage = null, isToastError = false) }
    }
  }

  private fun saveGeminiApiKey() {
    val trimmedKey = state.value.geminiApiKeyInput.trim()
    if (trimmedKey.isEmpty()) {
      setState { copy(error = AppError.MissingApiKey) }
      return
    }
    viewModelScope.launch {
      setState { copy(isSaving = true, error = null) }
      when (val result = authSessionRepository.saveGeminiApiKey(trimmedKey)) {
        is AppResult.Success -> {
          setState {
            copy(
              isSaving = false,
              geminiApiKeyInput = "",
              toastMessage = "Gemini API key saved",
              isToastError = false,
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isSaving = false, error = result.error) }
        }
      }
    }
  }

  private fun savePreferences() {
    val current = state.value
    val trimmedUpi = current.upiIdInput.trim()
    if (trimmedUpi.isNotEmpty() && !UpiValidator.isValid(trimmedUpi)) {
      setState {
        copy(
          upiError = true,
          error = AppError.Validation("upiId"),
        )
      }
      return
    }

    viewModelScope.launch {
      setState { copy(isSaving = true, error = null) }
      val trimmedShop = current.shopNameInput.trim()
      val update = ShopPreferencesUpdate(
        shopName = trimmedShop.ifEmpty { null },
        upiId = trimmedUpi.ifEmpty { null },
        preferredLanguage = current.selectedLanguage,
        voiceConsent = current.voiceConsent,
        clearShopName = trimmedShop.isEmpty(),
        clearUpiId = trimmedUpi.isEmpty(),
      )
      when (val result = settingsRepository.updatePreferences(update)) {
        is AppResult.Success -> {
          setState {
            copy(
              isSaving = false,
              toastMessage = "Preferences saved",
              isToastError = false,
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isSaving = false, error = result.error) }
        }
      }
    }
  }

  private fun signOut() {
    viewModelScope.launch {
      setState { copy(isSigningOut = true, error = null) }
      when (val result = authSessionRepository.signOut()) {
        is AppResult.Success -> {
          val msg = if (state.value.capabilities?.requiresGeminiApiKey == true) {
            "Gemini API key removed"
          } else {
            "Signed out"
          }
          setState {
            copy(
              isSigningOut = false,
              toastMessage = msg,
              isToastError = false,
            )
          }
          sendEffect(SettingsEffect.SignedOut)
        }
        is AppResult.Failure -> {
          setState { copy(isSigningOut = false, error = result.error) }
        }
      }
    }
  }

  private fun refresh() {
    viewModelScope.launch {
      setState { copy(isSaving = true, error = null) }
      settingsRepository.refreshPreferences()
      authSessionRepository.refreshSession()
      setState {
        copy(
          isSaving = false,
          toastMessage = "Session refreshed",
          isToastError = false,
        )
      }
    }
  }
}
