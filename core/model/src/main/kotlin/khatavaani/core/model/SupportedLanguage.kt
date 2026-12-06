package khatavaani.core.model

import kotlinx.serialization.Serializable

/**
 * ISO 639-1 supported languages matching kathavaani-backend and kathavaani-frontend.
 */
@Serializable
enum class SupportedLanguage(
  val code: String,
  val englishName: String,
  val nativeName: String,
) {
  ENGLISH("en", "English", "English"),
  TELUGU("te", "Telugu", "తెలుగు"),
  HINDI("hi", "Hindi", "हिन्दी"),
  TAMIL("ta", "Tamil", "தமிழ்"),
  KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
  MALAYALAM("ml", "Malayalam", "മലയാളം"),
  BENGALI("bn", "Bengali", "বাংলা"),
  MARATHI("mr", "Marathi", "मराठी"),
  GUJARATI("gu", "Gujarati", "ગુજરાતી"),
  PUNJABI("pa", "Punjabi", "ਪੰਜਾਬੀ"),
  ODIA("or", "Odia", "ଓଡ଼ିଆ"),
  ASSAMESE("as", "Assamese", "অসমীয়া"),
  URDU("ur", "Urdu", "اردو");

  companion object {
    fun fromCode(code: String?): SupportedLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
  }
}
