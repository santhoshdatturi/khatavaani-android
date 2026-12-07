package khatavaani.core.ui.common

import khatavaani.core.model.AppError

fun AppError.toUserMessage(): String = when (this) {
  AppError.NetworkUnavailable -> "Unable to connect. Check your internet connection and try again."
  AppError.Unauthorized -> "Invalid credentials or session expired. Please try again."
  AppError.CloudAuthNotConfigured -> "Cloud sign-in is not configured in this build."
  AppError.MissingApiKey -> "Please enter your Gemini API key to continue in Local mode."
  AppError.StorageFailure -> "Could not save your data on this device. Please try again."
  AppError.RequestTimeout -> "Request timed out. Please try again."
  AppError.RateLimited -> "Too many requests right now. Please wait a moment and try again."
  AppError.ServiceUnavailable -> "Service is temporarily unavailable. Please try again."
  AppError.InvalidResponse -> "Could not process the voice response. Please speak clearly and try again."
  is AppError.Message -> text
  is AppError.Validation -> when (field) {
    "upiId" -> "Enter a valid UPI ID (e.g. name@bank)."
    "credentials" -> "Enter a valid email and password (at least 8 characters for sign-up)."
    "code" -> "Enter the verification code sent to your email."
    "partyName" -> "Enter a name for the customer or supplier."
    "alias" -> "Enter an alias name."
    "amount" -> "Enter a valid amount greater than 0."
    "audio" -> "Audio recording is empty or could not be processed."
    else -> "Please check your input and try again."
  }
  AppError.Unknown -> "Something went wrong. Please try again."
}
