package khatavaani.data.cloud

import java.io.IOException
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.SupportedLanguage
import khatavaani.data.cloud.api.MeApi
import khatavaani.data.cloud.api.UserPreferencesDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response as RetrofitResponse

class CloudSettingsRepositoryTest {

  private class FakeMeApi : MeApi {
    var dto = UserPreferencesDto()
    var lastPatchPayload: JsonObject? = null
    var failure: Throwable? = null

    override suspend fun getMyPreferences(): UserPreferencesDto {
      failure?.let { throw it }
      return dto
    }

    override suspend fun updateMyPreferences(payload: JsonObject): UserPreferencesDto {
      failure?.let { throw it }
      lastPatchPayload = payload
      dto = dto.copy(
        preferredLanguage = (payload["preferred_language"] as? JsonPrimitive)?.content ?: dto.preferredLanguage,
        onboardingCompleted = (payload["onboarding_completed"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull()
          ?: dto.onboardingCompleted,
        voiceRecordingConsent = (payload["voice_recording_consent"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull()
          ?: dto.voiceRecordingConsent,
        shopName = when (val v = payload["shop_name"]) {
          is JsonNull -> null
          is JsonPrimitive -> v.content
          else -> dto.shopName
        },
        upiId = when (val v = payload["upi_id"]) {
          is JsonNull -> null
          is JsonPrimitive -> v.content
          else -> dto.upiId
        },
      )
      return dto
    }
  }

  @Test
  fun `refreshPreferences updates flow and maps errors`() = runTest {
    val api = FakeMeApi().apply {
      dto = UserPreferencesDto(
        preferredLanguage = "te",
        onboardingCompleted = true,
        voiceRecordingConsent = true,
        shopName = "Vaani Stores",
        upiId = "vaani@icici",
      )
    }
    val repo = CloudSettingsRepository(api)

    val result = repo.refreshPreferences()
    assertTrue(result is AppResult.Success)
    val prefs = repo.observePreferences().first()
    assertEquals(SupportedLanguage.TELUGU, prefs.preferredLanguage)
    assertEquals("Vaani Stores", prefs.shopName)
    assertEquals("vaani@icici", prefs.upiId)
    assertTrue(prefs.isOnboarded)

    api.failure = IOException("timeout")
    val netError = repo.refreshPreferences()
    assertEquals(AppResult.Failure(AppError.NetworkUnavailable), netError)

    api.failure = HttpException(
      RetrofitResponse.error<UserPreferencesDto>(
        401,
        "{}".toResponseBody("application/json".toMediaType()),
      ),
    )
    val authError = repo.refreshPreferences()
    assertEquals(AppResult.Failure(AppError.Unauthorized), authError)
  }

  @Test
  fun `updatePreferences sends patch payload and validates UPI`() = runTest {
    val api = FakeMeApi()
    val repo = CloudSettingsRepository(api)

    val invalid = repo.updatePreferences(ShopPreferencesUpdate(upiId = "bad-upi"))
    assertEquals(AppResult.Failure(AppError.Validation("upiId")), invalid)

    val valid = repo.updatePreferences(
      ShopPreferencesUpdate(
        shopName = "  Kirana   Hub ",
        upiId = "kirana@sbi",
        preferredLanguage = SupportedLanguage.KANNADA,
        voiceConsent = true,
        isOnboarded = true,
      ),
    )
    assertTrue(valid is AppResult.Success)
    assertEquals(JsonPrimitive("kn"), api.lastPatchPayload?.get("preferred_language"))
    assertEquals(JsonPrimitive("Kirana Hub"), api.lastPatchPayload?.get("shop_name"))

    val cleared = repo.updatePreferences(ShopPreferencesUpdate(clearShopName = true, clearUpiId = true))
    assertTrue(cleared is AppResult.Success)
    assertEquals(JsonNull, api.lastPatchPayload?.get("shop_name"))
    assertEquals(JsonNull, api.lastPatchPayload?.get("upi_id"))
    assertNull(repo.observePreferences().first().shopName)
  }

  @Test
  fun `AuthTokenInterceptor attaches Bearer header when token is present`() {
    val interceptor = AuthTokenInterceptor(
      object : AuthTokenProvider {
        override suspend fun getBearerToken(): String = "jwt-token-123"
      },
    )
    var capturedHeader: String? = null
    val client = OkHttpClient.Builder()
      .addInterceptor(interceptor)
      .addInterceptor { chain ->
        capturedHeader = chain.request().header("Authorization")
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body("{}".toResponseBody("application/json".toMediaType()))
          .build()
      }
      .build()

    client.newCall(Request.Builder().url("http://localhost/v1/me/preferences").build()).execute()
    assertEquals("Bearer jwt-token-123", capturedHeader)
  }
}
