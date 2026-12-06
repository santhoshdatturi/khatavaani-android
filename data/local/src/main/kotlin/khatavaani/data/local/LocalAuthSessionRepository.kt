package khatavaani.data.local

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.AuthStatus
import khatavaani.core.model.CloudSignUpOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class LocalAuthSessionRepository @Inject constructor(
  private val apiKeyStore: ApiKeyStore,
) : AuthSessionRepository {

  override fun observeAuthStatus(): Flow<AuthStatus> =
    apiKeyStore.hasApiKey.map { hasKey ->
      if (hasKey) {
        AuthStatus.Authenticated(displayLabel = "Local Gemini Key")
      } else {
        AuthStatus.Unauthenticated
      }
    }

  override suspend fun saveGeminiApiKey(apiKey: String): AppResult<Unit> {
    val trimmed = apiKey.trim()
    if (trimmed.isEmpty()) {
      return AppResult.Failure(AppError.MissingApiKey)
    }
    return try {
      apiKeyStore.saveApiKey(trimmed)
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }

  override suspend fun signInWithEmailPassword(email: String, password: String): AppResult<AuthStatus> =
    AppResult.Failure(AppError.Unknown)

  override suspend fun signUpWithEmailPassword(
    email: String,
    password: String,
    firstName: String?,
  ): AppResult<CloudSignUpOutcome> = AppResult.Failure(AppError.Unknown)

  override suspend fun verifySignUpEmailCode(code: String): AppResult<AuthStatus> =
    AppResult.Failure(AppError.Unknown)

  override suspend fun signInWithGoogle(): AppResult<AuthStatus> =
    AppResult.Failure(AppError.Unknown)

  override suspend fun signOut(): AppResult<Unit> = try {
    apiKeyStore.clearApiKey()
    AppResult.Success(Unit)
  } catch (e: Exception) {
    AppResult.Failure(AppError.StorageFailure)
  }

  override suspend fun refreshSession(): AppResult<AuthStatus> = try {
    val key = apiKeyStore.getApiKey()
    if (!key.isNullOrBlank()) {
      AppResult.Success(AuthStatus.Authenticated(displayLabel = "Local Gemini Key"))
    } else {
      AppResult.Success(AuthStatus.Unauthenticated)
    }
  } catch (e: Exception) {
    AppResult.Failure(AppError.StorageFailure)
  }
}
