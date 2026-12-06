package khatavaani.core.ui.common

import khatavaani.core.model.AppError

fun AppError.toUserMessage(): String = when (this) {
  AppError.NetworkUnavailable -> "Unable to connect. Check your internet connection and try again."
  AppError.Unauthorized -> "Invalid credentials or session expired. Please try again."
  AppError.CloudAuthNotConfigured -> "Cloud sign-in is not configured in this build."
  AppError.MissingApiKey -> "Please enter your Gemini API key to continue in Local mode."
  AppError.StorageFailure -> "Could not save your data on this device. Please try again."
  is AppError.Validation -> when (field) {
    "upiId" -> "Enter a valid UPI ID (e.g. name@bank)."
    "credentials" -> "Enter a valid email and password (at least 8 characters for sign-up)."
    "code" -> "Enter the verification code sent to your email."
    "partyName" -> "Enter a name for the customer or supplier."
    "alias" -> "Enter an alias name."
    "amount" -> "Enter a valid amount greater than 0."
    else -> "Please check your input and try again."
  }
  AppError.Unknown -> "Something went wrong. Please try again."
}
