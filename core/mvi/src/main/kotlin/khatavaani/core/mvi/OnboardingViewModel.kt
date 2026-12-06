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
import khatavaani.core.model.CloudSignUpOutcome
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.SupportedLanguage
import khatavaani.core.model.UpiValidator
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

enum class OnboardingStep {
  MODE,
  AUTH,
  PREFERENCES,
}

data class OnboardingState(
  val step: OnboardingStep = OnboardingStep.MODE,
  val activeMode: AppMode = AppMode.CLOUD,
  val capabilities: AppCapabilities? = null,
  val authStatus: AuthStatus = AuthStatus.Unauthenticated,
  val selectedLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
  val shopName: String = "",
  val upiId: String = "",
  val voiceConsent: Boolean = false,
  val geminiApiKeyInput: String = "",
  val isSignUpMode: Boolean = false,
  val cloudNameInput: String = "",
  val cloudEmailInput: String = "",
  val cloudPasswordInput: String = "",
  val awaitingEmailVerification: Boolean = false,
  val cloudVerificationCodeInput: String = "",
  val isSubmitting: Boolean = false,
  val error: AppError? = null,
  val upiError: Boolean = false,
) : UiState

sealed interface OnboardingIntent : UiIntent {
  data class SelectMode(val mode: AppMode) : OnboardingIntent
  data object BackToMode : OnboardingIntent
  data object BackToAuth : OnboardingIntent
  data object ContinueFromAuth : OnboardingIntent
  data class SelectLanguage(val language: SupportedLanguage) : OnboardingIntent
  data class UpdateShopName(val value: String) : OnboardingIntent
  data class UpdateUpiId(val value: String) : OnboardingIntent
  data class ToggleVoiceConsent(val consented: Boolean) : OnboardingIntent
  data class UpdateGeminiApiKey(val value: String) : OnboardingIntent
  data object SaveGeminiApiKeyAndContinue : OnboardingIntent
  data class SetCloudAuthMode(val isSignUp: Boolean) : OnboardingIntent
  data class UpdateCloudName(val value: String) : OnboardingIntent
  data class UpdateCloudEmail(val value: String) : OnboardingIntent
  data class UpdateCloudPassword(val value: String) : OnboardingIntent
  data class UpdateCloudVerificationCode(val value: String) : OnboardingIntent
  data object SubmitCloudAuth : OnboardingIntent
  data object VerifyCloudEmailCode : OnboardingIntent
  data object SignInWithGoogle : OnboardingIntent
  data object CompleteOnboarding : OnboardingIntent
  data object DismissError : OnboardingIntent
}

sealed interface OnboardingEffect : UiEffect {
  data object OnboardingCompleted : OnboardingEffect
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
  private val appModeRepository: AppModeRepository,
  private val capabilitiesProvider: CapabilitiesProvider,
  private val settingsRepository: SettingsRepository,
  private val authSessionRepository: AuthSessionRepository,
) : MVIViewModel<OnboardingState, OnboardingIntent, OnboardingEffect>(OnboardingState()) {

  private var initializedFromPrefs = false

  init {
    combine(
      appModeRepository.activeMode,
      authSessionRepository.observeAuthStatus(),
      settingsRepository.observePreferences(),
    ) { mode, auth, prefs ->
      Triple(mode, auth, prefs)
    }
      .onEach { (mode, auth, prefs) ->
        setState {
          val shouldHydrate = !initializedFromPrefs
          if (shouldHydrate) {
            initializedFromPrefs = true
          }
          copy(
            activeMode = mode,
            capabilities = capabilitiesProvider.getCapabilities(),
            authStatus = auth,
            selectedLanguage = if (shouldHydrate) prefs.preferredLanguage else selectedLanguage,
            shopName = if (shouldHydrate) prefs.shopName.orEmpty() else shopName,
            upiId = if (shouldHydrate) prefs.upiId.orEmpty() else upiId,
            voiceConsent = if (shouldHydrate) prefs.voiceConsent else voiceConsent,
          )
        }
      }
      .launchIn(viewModelScope)
  }

  override fun onIntent(intent: OnboardingIntent) {
    when (intent) {
      is OnboardingIntent.SelectMode -> {
        viewModelScope.launch {
          appModeRepository.setMode(intent.mode)
          setState {
            copy(
              activeMode = intent.mode,
              capabilities = capabilitiesProvider.getCapabilities(),
              step = OnboardingStep.AUTH,
              error = null,
            )
          }
        }
      }
      is OnboardingIntent.BackToMode -> {
        setState {
          copy(
            step = OnboardingStep.MODE,
            awaitingEmailVerification = false,
            error = null,
          )
        }
      }
      is OnboardingIntent.BackToAuth -> {
        setState { copy(step = OnboardingStep.AUTH, error = null) }
      }
      is OnboardingIntent.ContinueFromAuth -> {
        setState { copy(step = OnboardingStep.PREFERENCES, error = null) }
      }
      is OnboardingIntent.SelectLanguage -> {
        setState { copy(selectedLanguage = intent.language, error = null) }
      }
      is OnboardingIntent.UpdateShopName -> {
        setState { copy(shopName = intent.value, error = null) }
      }
      is OnboardingIntent.UpdateUpiId -> {
        setState { copy(upiId = intent.value, upiError = false, error = null) }
      }
      is OnboardingIntent.ToggleVoiceConsent -> {
        setState { copy(voiceConsent = intent.consented, error = null) }
      }
      is OnboardingIntent.UpdateGeminiApiKey -> {
        setState { copy(geminiApiKeyInput = intent.value, error = null) }
      }
      is OnboardingIntent.SaveGeminiApiKeyAndContinue -> saveGeminiApiKeyAndContinue()
      is OnboardingIntent.SetCloudAuthMode -> {
        setState {
          copy(
            isSignUpMode = intent.isSignUp,
            awaitingEmailVerification = false,
            cloudVerificationCodeInput = "",
            error = null,
          )
        }
      }
      is OnboardingIntent.UpdateCloudName -> {
        setState { copy(cloudNameInput = intent.value, error = null) }
      }
      is OnboardingIntent.UpdateCloudEmail -> {
        setState { copy(cloudEmailInput = intent.value, error = null) }
      }
      is OnboardingIntent.UpdateCloudPassword -> {
        setState { copy(cloudPasswordInput = intent.value, error = null) }
      }
      is OnboardingIntent.UpdateCloudVerificationCode -> {
        setState { copy(cloudVerificationCodeInput = intent.value, error = null) }
      }
      is OnboardingIntent.SubmitCloudAuth -> submitCloudAuth()
      is OnboardingIntent.VerifyCloudEmailCode -> verifyCloudEmailCode()
      is OnboardingIntent.SignInWithGoogle -> signInWithGoogle()
      is OnboardingIntent.CompleteOnboarding -> completeOnboarding()
      is OnboardingIntent.DismissError -> setState { copy(error = null) }
    }
  }

  private fun saveGeminiApiKeyAndContinue() {
    val current = state.value
    val trimmedKey = current.geminiApiKeyInput.trim()

    if (trimmedKey.isEmpty()) {
      if (current.authStatus is AuthStatus.Authenticated) {
        setState { copy(step = OnboardingStep.PREFERENCES, error = null) }
      } else {
        setState { copy(error = AppError.MissingApiKey) }
      }
      return
    }

    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      when (val result = authSessionRepository.saveGeminiApiKey(trimmedKey)) {
        is AppResult.Success -> {
          setState {
            copy(
              isSubmitting = false,
              geminiApiKeyInput = "",
              step = OnboardingStep.PREFERENCES,
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }

  private fun submitCloudAuth() {
    val current = state.value
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      if (current.isSignUpMode) {
        when (
          val result = authSessionRepository.signUpWithEmailPassword(
            email = current.cloudEmailInput,
            password = current.cloudPasswordInput,
            firstName = current.cloudNameInput.ifBlank { null },
          )
        ) {
          is AppResult.Success -> {
            when (result.data) {
              CloudSignUpOutcome.COMPLETE -> {
                setState {
                  copy(
                    isSubmitting = false,
                    cloudPasswordInput = "",
                    step = OnboardingStep.PREFERENCES,
                  )
                }
              }
              CloudSignUpOutcome.NEEDS_EMAIL_VERIFICATION -> {
                setState {
                  copy(
                    isSubmitting = false,
                    awaitingEmailVerification = true,
                  )
                }
              }
            }
          }
          is AppResult.Failure -> {
            setState { copy(isSubmitting = false, error = result.error) }
          }
        }
      } else {
        when (
          val result = authSessionRepository.signInWithEmailPassword(
            email = current.cloudEmailInput,
            password = current.cloudPasswordInput,
          )
        ) {
          is AppResult.Success -> {
            setState {
              copy(
                isSubmitting = false,
                cloudPasswordInput = "",
                step = OnboardingStep.PREFERENCES,
              )
            }
          }
          is AppResult.Failure -> {
            setState { copy(isSubmitting = false, error = result.error) }
          }
        }
      }
    }
  }

  private fun verifyCloudEmailCode() {
    val current = state.value
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      when (val result = authSessionRepository.verifySignUpEmailCode(current.cloudVerificationCodeInput)) {
        is AppResult.Success -> {
          setState {
            copy(
              isSubmitting = false,
              awaitingEmailVerification = false,
              cloudVerificationCodeInput = "",
              cloudPasswordInput = "",
              step = OnboardingStep.PREFERENCES,
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }

  private fun signInWithGoogle() {
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      when (val result = authSessionRepository.signInWithGoogle()) {
        is AppResult.Success -> {
          setState {
            copy(
              isSubmitting = false,
              step = OnboardingStep.PREFERENCES,
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }

  private fun completeOnboarding() {
    val current = state.value
    val trimmedUpi = current.upiId.trim()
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
      setState { copy(isSubmitting = true, error = null) }

      val trimmedShop = current.shopName.trim()
      val update = ShopPreferencesUpdate(
        shopName = trimmedShop.ifEmpty { null },
        upiId = trimmedUpi.ifEmpty { null },
        preferredLanguage = current.selectedLanguage,
        voiceConsent = current.voiceConsent,
        isOnboarded = true,
        clearShopName = trimmedShop.isEmpty(),
        clearUpiId = trimmedUpi.isEmpty(),
      )

      when (val result = settingsRepository.updatePreferences(update)) {
        is AppResult.Success -> {
          setState { copy(isSubmitting = false) }
          sendEffect(OnboardingEffect.OnboardingCompleted)
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }
}
