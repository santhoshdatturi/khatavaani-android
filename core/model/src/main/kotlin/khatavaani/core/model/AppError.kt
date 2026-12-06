package khatavaani.core.model

/**
 * Typed domain error hierarchy mapped at the data boundary.
 * UI layers render user-friendly copy from these types rather than raw exception messages.
 */
sealed interface AppError {
  data object NetworkUnavailable : AppError
  data object Unauthorized : AppError
  data object CloudAuthNotConfigured : AppError
  data object MissingApiKey : AppError
  data object StorageFailure : AppError
  data class Validation(val field: String) : AppError
  data object Unknown : AppError
}
