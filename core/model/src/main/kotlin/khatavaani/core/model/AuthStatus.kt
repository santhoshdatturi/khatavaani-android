package khatavaani.core.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface AuthStatus {
  @Serializable
  data object Unauthenticated : AuthStatus

  @Serializable
  data class Authenticated(
    val displayLabel: String? = null,
    val email: String? = null,
  ) : AuthStatus
}

enum class CloudSignUpOutcome {
  COMPLETE,
  NEEDS_EMAIL_VERIFICATION,
}
