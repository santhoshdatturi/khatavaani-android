package khatavaani.data.cloud

import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signin.SignIn
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.attemptVerification
import com.clerk.api.signup.sendEmailCode
import com.clerk.api.sso.OAuthProvider
import com.clerk.api.user.User
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.AuthStatus
import khatavaani.core.model.CloudSignUpOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class CloudAuthSessionRepository @Inject constructor() : AuthSessionRepository {

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeAuthStatus(): Flow<AuthStatus> =
    Clerk.isInitialized.flatMapLatest { initialized ->
      if (!initialized) {
        flowOf(AuthStatus.Unauthenticated)
      } else {
        Clerk.userFlow.map { user -> user.toAuthStatus() }
      }
    }

  override suspend fun saveGeminiApiKey(apiKey: String): AppResult<Unit> =
    AppResult.Failure(AppError.Unknown)

  override suspend fun signInWithEmailPassword(
    email: String,
    password: String,
  ): AppResult<AuthStatus> {
    if (!Clerk.isInitialized.value) {
      return AppResult.Failure(AppError.CloudAuthNotConfigured)
    }
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty() || password.isEmpty()) {
      return AppResult.Failure(AppError.Validation("credentials"))
    }
    return when (
      val result = Clerk.auth.signInWithPassword {
        identifier = trimmedEmail
        this.password = password
      }
    ) {
      is ClerkResult.Success -> {
        val signIn = result.value
        if (signIn.status == SignIn.Status.COMPLETE && signIn.createdSessionId != null) {
          Clerk.auth.setActive(sessionId = signIn.createdSessionId!!)
          AppResult.Success(Clerk.user.toAuthStatus())
        } else {
          AppResult.Failure(AppError.Unauthorized)
        }
      }
      is ClerkResult.Failure -> AppResult.Failure(AppError.Unauthorized)
    }
  }

  override suspend fun signUpWithEmailPassword(
    email: String,
    password: String,
    firstName: String?,
  ): AppResult<CloudSignUpOutcome> {
    if (!Clerk.isInitialized.value) {
      return AppResult.Failure(AppError.CloudAuthNotConfigured)
    }
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty() || password.length < 8) {
      return AppResult.Failure(AppError.Validation("credentials"))
    }
    return when (
      val result = Clerk.auth.signUp {
        this.email = trimmedEmail
        this.password = password
        if (!firstName.isNullOrBlank()) {
          this.firstName = firstName.trim()
        }
      }
    ) {
      is ClerkResult.Success -> {
        val signUp = result.value
        if (signUp.status == SignUp.Status.COMPLETE && signUp.createdSessionId != null) {
          Clerk.auth.setActive(sessionId = signUp.createdSessionId!!)
          AppResult.Success(CloudSignUpOutcome.COMPLETE)
        } else {
          signUp.sendEmailCode()
          AppResult.Success(CloudSignUpOutcome.NEEDS_EMAIL_VERIFICATION)
        }
      }
      is ClerkResult.Failure -> AppResult.Failure(AppError.Unauthorized)
    }
  }

  override suspend fun verifySignUpEmailCode(code: String): AppResult<AuthStatus> {
    if (!Clerk.isInitialized.value) {
      return AppResult.Failure(AppError.CloudAuthNotConfigured)
    }
    val currentSignUp = Clerk.auth.currentSignUp ?: return AppResult.Failure(AppError.Unauthorized)
    val trimmedCode = code.trim()
    if (trimmedCode.isEmpty()) {
      return AppResult.Failure(AppError.Validation("code"))
    }
    return when (
      val result = currentSignUp.attemptVerification(
        SignUp.AttemptVerificationParams.EmailCode(code = trimmedCode),
      )
    ) {
      is ClerkResult.Success -> {
        val signUp = result.value
        if (signUp.status == SignUp.Status.COMPLETE && signUp.createdSessionId != null) {
          Clerk.auth.setActive(sessionId = signUp.createdSessionId!!)
          AppResult.Success(Clerk.user.toAuthStatus())
        } else {
          AppResult.Failure(AppError.Unauthorized)
        }
      }
      is ClerkResult.Failure -> AppResult.Failure(AppError.Unauthorized)
    }
  }

  override suspend fun signInWithGoogle(): AppResult<AuthStatus> {
    if (!Clerk.isInitialized.value) {
      return AppResult.Failure(AppError.CloudAuthNotConfigured)
    }
    return when (val result = Clerk.auth.signInWithOAuth(OAuthProvider.GOOGLE)) {
      is ClerkResult.Success -> {
        val oauthResult = result.value
        val sessionId = oauthResult.signIn?.createdSessionId ?: oauthResult.signUp?.createdSessionId
        if (sessionId != null) {
          Clerk.auth.setActive(sessionId = sessionId)
        }
        AppResult.Success(Clerk.user.toAuthStatus())
      }
      is ClerkResult.Failure -> AppResult.Failure(AppError.Unauthorized)
    }
  }

  override suspend fun signOut(): AppResult<Unit> {
    if (!Clerk.isInitialized.value) return AppResult.Success(Unit)
    return when (Clerk.auth.signOut()) {
      is ClerkResult.Success -> AppResult.Success(Unit)
      is ClerkResult.Failure -> AppResult.Failure(AppError.NetworkUnavailable)
    }
  }

  override suspend fun refreshSession(): AppResult<AuthStatus> {
    if (!Clerk.isInitialized.value) {
      return AppResult.Failure(AppError.CloudAuthNotConfigured)
    }
    return when (Clerk.refreshClient()) {
      is ClerkResult.Success -> AppResult.Success(Clerk.user.toAuthStatus())
      is ClerkResult.Failure -> AppResult.Failure(AppError.NetworkUnavailable)
    }
  }

  private fun User?.toAuthStatus(): AuthStatus {
    if (this == null) return AuthStatus.Unauthenticated
    val fullName = listOfNotNull(firstName, lastName)
      .joinToString(" ")
      .trim()
      .ifEmpty { username ?: "Cloud Account" }
    val email = primaryEmailAddress?.emailAddress
    return AuthStatus.Authenticated(
      displayLabel = fullName,
      email = email,
    )
  }
}
