package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.LocalData
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.AuthStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

@Singleton
class RuntimeAuthSessionRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudAuthSessionRepository: AuthSessionRepository,
  @param:LocalData private val localAuthSessionRepository: AuthSessionRepository,
) : AuthSessionRepository {

  private fun delegateFor(mode: AppMode): AuthSessionRepository = when (mode) {
    AppMode.CLOUD -> cloudAuthSessionRepository
    AppMode.LOCAL -> localAuthSessionRepository
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeAuthStatus(): Flow<AuthStatus> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observeAuthStatus()
    }

  override suspend fun saveGeminiApiKey(apiKey: String): AppResult<Unit> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).saveGeminiApiKey(apiKey)
  }

  override suspend fun signInWithEmailPassword(email: String, password: String): AppResult<AuthStatus> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).signInWithEmailPassword(email, password)
  }

  override suspend fun signUpWithEmailPassword(
    email: String,
    password: String,
    firstName: String?,
  ): AppResult<khatavaani.core.model.CloudSignUpOutcome> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).signUpWithEmailPassword(email, password, firstName)
  }

  override suspend fun verifySignUpEmailCode(code: String): AppResult<AuthStatus> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).verifySignUpEmailCode(code)
  }

  override suspend fun signInWithGoogle(): AppResult<AuthStatus> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).signInWithGoogle()
  }

  override suspend fun signOut(): AppResult<Unit> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).signOut()
  }

  override suspend fun refreshSession(): AppResult<AuthStatus> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).refreshSession()
  }
}
