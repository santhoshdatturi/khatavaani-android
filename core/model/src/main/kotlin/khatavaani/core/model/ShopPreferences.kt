package khatavaani.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ShopPreferences(
  val shopName: String? = null,
  val upiId: String? = null,
  val preferredLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
  val voiceConsent: Boolean = false,
  val isOnboarded: Boolean = false,
)

@Serializable
data class ShopPreferencesUpdate(
  val shopName: String? = null,
  val upiId: String? = null,
  val preferredLanguage: SupportedLanguage? = null,
  val voiceConsent: Boolean? = null,
  val isOnboarded: Boolean? = null,
  val clearShopName: Boolean = false,
  val clearUpiId: Boolean = false,
)

object UpiValidator {
  private val pattern = Regex("^[a-zA-Z0-9._-]{2,}@[a-zA-Z0-9.-]{2,}$")

  fun isValid(upiId: String): Boolean = pattern.matches(upiId.trim())
}
