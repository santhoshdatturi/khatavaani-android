package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.AuthStatus
import khatavaani.core.model.CloudSignUpOutcome
import kotlinx.coroutines.flow.Flow

/**
 * Observes and manages authentication / API key state for the active runtime mode.
 */
interface AuthSessionRepository {
  fun observeAuthStatus(): Flow<AuthStatus>
  suspend fun saveGeminiApiKey(apiKey: String): AppResult<Unit>
  suspend fun signInWithEmailPassword(email: String, password: String): AppResult<AuthStatus>
  suspend fun signUpWithEmailPassword(
    email: String,
    password: String,
    firstName: String? = null,
  ): AppResult<CloudSignUpOutcome>
  suspend fun verifySignUpEmailCode(code: String): AppResult<AuthStatus>
  suspend fun signInWithGoogle(): AppResult<AuthStatus>
  suspend fun signOut(): AppResult<Unit>
  suspend fun refreshSession(): AppResult<AuthStatus>
}
