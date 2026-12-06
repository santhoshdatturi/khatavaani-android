package khatavaani.data.cloud

import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.SupportedLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

@Serializable
data class UserPreferencesDto(
  @SerialName("preferred_language") val preferredLanguage: String = "en",
  @SerialName("onboarding_completed") val onboardingCompleted: Boolean = false,
  @SerialName("voice_recording_consent") val voiceRecordingConsent: Boolean = false,
  @SerialName("shop_name") val shopName: String? = null,
  @SerialName("upi_id") val upiId: String? = null,
) {
  fun toDomain(): ShopPreferences = ShopPreferences(
    shopName = shopName,
    upiId = upiId,
    preferredLanguage = SupportedLanguage.fromCode(preferredLanguage),
    voiceConsent = voiceRecordingConsent,
    isOnboarded = onboardingCompleted,
  )
}

interface KhataVaaniApi {
  @GET("v1/me/preferences")
  suspend fun getMyPreferences(): UserPreferencesDto

  @PATCH("v1/me/preferences")
  suspend fun updateMyPreferences(@Body payload: JsonObject): UserPreferencesDto
}
