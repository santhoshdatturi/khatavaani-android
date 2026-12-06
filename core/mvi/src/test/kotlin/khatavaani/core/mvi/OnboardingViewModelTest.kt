package khatavaani.core.mvi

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
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.SupportedLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

  private val dispatcher = StandardTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private class FakeAppModeRepo(initial: AppMode = AppMode.LOCAL) : AppModeRepository {
    private val flow = MutableStateFlow(initial)
    override val activeMode: Flow<AppMode> = flow.asStateFlow()
    override suspend fun setMode(mode: AppMode) {
      flow.value = mode
    }
  }

  private class FakeCapabilitiesProvider : CapabilitiesProvider {
    override fun getCapabilities(): AppCapabilities = AppCapabilities(
      modeName = "Local",
      usesCloudAccount = false,
      requiresGeminiApiKey = true,
      supportsDriveBackup = true,
    )
  }

  private class FakeSettingsRepo : SettingsRepository {
    val flow = MutableStateFlow(ShopPreferences())
    override fun observePreferences(): Flow<ShopPreferences> = flow.asStateFlow()
    override suspend fun refreshPreferences(): AppResult<ShopPreferences> = AppResult.Success(flow.value)
    override suspend fun updatePreferences(update: ShopPreferencesUpdate): AppResult<ShopPreferences> {
      val next = flow.value.copy(
        shopName = if (update.clearShopName) null else update.shopName ?: flow.value.shopName,
        upiId = if (update.clearUpiId) null else update.upiId ?: flow.value.upiId,
        preferredLanguage = update.preferredLanguage ?: flow.value.preferredLanguage,
        voiceConsent = update.voiceConsent ?: flow.value.voiceConsent,
        isOnboarded = update.isOnboarded ?: flow.value.isOnboarded,
      )
      flow.value = next
      return AppResult.Success(next)
    }

    override suspend fun clearAll(): AppResult<Unit> {
      flow.value = ShopPreferences()
      return AppResult.Success(Unit)
    }
  }

  private class FakeAuthRepo : AuthSessionRepository {
    val flow = MutableStateFlow<AuthStatus>(AuthStatus.Unauthenticated)
    var savedKey: String? = null
    override fun observeAuthStatus(): Flow<AuthStatus> = flow.asStateFlow()
    override suspend fun saveGeminiApiKey(apiKey: String): AppResult<Unit> {
      savedKey = apiKey
      flow.value = AuthStatus.Authenticated("Local Gemini Key")
      return AppResult.Success(Unit)
    }
    override suspend fun signInWithEmailPassword(email: String, password: String): AppResult<AuthStatus> {
      val auth = AuthStatus.Authenticated(displayLabel = email, email = email)
      flow.value = auth
      return AppResult.Success(auth)
    }
    override suspend fun signUpWithEmailPassword(
      email: String,
      password: String,
      firstName: String?,
    ): AppResult<CloudSignUpOutcome> = AppResult.Success(CloudSignUpOutcome.NEEDS_EMAIL_VERIFICATION)
    override suspend fun verifySignUpEmailCode(code: String): AppResult<AuthStatus> {
      val auth = AuthStatus.Authenticated(displayLabel = "Verified", email = "user@example.com")
      flow.value = auth
      return AppResult.Success(auth)
    }
    override suspend fun signInWithGoogle(): AppResult<AuthStatus> {
      val auth = AuthStatus.Authenticated(displayLabel = "Google User", email = "user@gmail.com")
      flow.value = auth
      return AppResult.Success(auth)
    }
    override suspend fun signOut(): AppResult<Unit> {
      savedKey = null
      flow.value = AuthStatus.Unauthenticated
      return AppResult.Success(Unit)
    }
    override suspend fun refreshSession(): AppResult<AuthStatus> = AppResult.Success(flow.value)
  }

  @Test
  fun `selecting mode advances to AUTH and requires Gemini API key in local mode`() = runTest {
    val modeRepo = FakeAppModeRepo(AppMode.CLOUD)
    val vm = OnboardingViewModel(
      modeRepo,
      FakeCapabilitiesProvider(),
      FakeSettingsRepo(),
      FakeAuthRepo(),
    )
    advanceUntilIdle()

    assertEquals(OnboardingStep.MODE, vm.state.value.step)
    vm.onIntent(OnboardingIntent.SelectMode(AppMode.LOCAL))
    advanceUntilIdle()

    assertEquals(AppMode.LOCAL, vm.state.value.activeMode)
    assertEquals(OnboardingStep.AUTH, vm.state.value.step)

    vm.onIntent(OnboardingIntent.SaveGeminiApiKeyAndContinue)
    advanceUntilIdle()

    assertEquals(AppError.MissingApiKey, vm.state.value.error)
    assertEquals(OnboardingStep.AUTH, vm.state.value.step)
  }

  @Test
  fun `step-by-step onboarding saves key, preferences, and emits effect`() = runTest {
    val modeRepo = FakeAppModeRepo(AppMode.LOCAL)
    val settingsRepo = FakeSettingsRepo()
    val authRepo = FakeAuthRepo()
    val vm = OnboardingViewModel(
      modeRepo,
      FakeCapabilitiesProvider(),
      settingsRepo,
      authRepo,
    )
    advanceUntilIdle()

    vm.onIntent(OnboardingIntent.SelectMode(AppMode.LOCAL))
    advanceUntilIdle()

    vm.onIntent(OnboardingIntent.UpdateGeminiApiKey("AIzaValidKey"))
    vm.onIntent(OnboardingIntent.SaveGeminiApiKeyAndContinue)
    advanceUntilIdle()

    assertEquals("AIzaValidKey", authRepo.savedKey)
    assertEquals(OnboardingStep.PREFERENCES, vm.state.value.step)

    vm.onIntent(OnboardingIntent.SelectLanguage(SupportedLanguage.HINDI))
    vm.onIntent(OnboardingIntent.UpdateShopName("Anand Mart"))
    vm.onIntent(OnboardingIntent.UpdateUpiId("anand@upi"))
    vm.onIntent(OnboardingIntent.ToggleVoiceConsent(true))
    vm.onIntent(OnboardingIntent.CompleteOnboarding)
    advanceUntilIdle()

    assertTrue(settingsRepo.flow.value.isOnboarded)
    assertEquals(SupportedLanguage.HINDI, settingsRepo.flow.value.preferredLanguage)
    assertEquals("Anand Mart", settingsRepo.flow.value.shopName)
    assertEquals("anand@upi", settingsRepo.flow.value.upiId)
    assertTrue(settingsRepo.flow.value.voiceConsent)
    assertEquals(OnboardingEffect.OnboardingCompleted, vm.effects.first())
  }

  @Test
  fun `cloud sign up triggers email verification then advances to preferences`() = runTest {
    val modeRepo = FakeAppModeRepo(AppMode.CLOUD)
    val vm = OnboardingViewModel(
      modeRepo,
      FakeCapabilitiesProvider(),
      FakeSettingsRepo(),
      FakeAuthRepo(),
    )
    advanceUntilIdle()

    vm.onIntent(OnboardingIntent.SelectMode(AppMode.CLOUD))
    advanceUntilIdle()

    vm.onIntent(OnboardingIntent.SetCloudAuthMode(isSignUp = true))
    vm.onIntent(OnboardingIntent.UpdateCloudEmail("shop@example.com"))
    vm.onIntent(OnboardingIntent.UpdateCloudPassword("password123"))
    vm.onIntent(OnboardingIntent.SubmitCloudAuth)
    advanceUntilIdle()

    assertTrue(vm.state.value.awaitingEmailVerification)
    assertEquals(OnboardingStep.AUTH, vm.state.value.step)

    vm.onIntent(OnboardingIntent.UpdateCloudVerificationCode("123456"))
    vm.onIntent(OnboardingIntent.VerifyCloudEmailCode)
    advanceUntilIdle()

    assertEquals(OnboardingStep.PREFERENCES, vm.state.value.step)
  }
}
