package khatavaani.data.cloud

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.UpiValidator
import khatavaani.data.cloud.api.MeApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import retrofit2.HttpException

@Singleton
class CloudSettingsRepository @Inject constructor(
  private val api: MeApi,
) : SettingsRepository {

  private val preferencesState = MutableStateFlow(ShopPreferences())

  override fun observePreferences(): Flow<ShopPreferences> = preferencesState.asStateFlow()

  override suspend fun refreshPreferences(): AppResult<ShopPreferences> = try {
    val domain = api.getMyPreferences().toDomain()
    preferencesState.value = domain
    AppResult.Success(domain)
  } catch (e: HttpException) {
    AppResult.Failure(mapHttpError(e))
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  override suspend fun updatePreferences(update: ShopPreferencesUpdate): AppResult<ShopPreferences> {
    val cleanedUpi = update.upiId?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanedUpi != null && !UpiValidator.isValid(cleanedUpi)) {
      return AppResult.Failure(AppError.Validation("upiId"))
    }

    val payload = buildJsonObject {
      update.preferredLanguage?.let { put("preferred_language", JsonPrimitive(it.code)) }
      update.isOnboarded?.let { put("onboarding_completed", JsonPrimitive(it)) }
      update.voiceConsent?.let { put("voice_recording_consent", JsonPrimitive(it)) }

      if (update.clearShopName) {
        put("shop_name", JsonNull)
      } else {
        update.shopName?.let { raw ->
          val cleaned = raw.trim().replace(Regex("\\s+"), " ")
          put("shop_name", if (cleaned.isEmpty()) JsonNull else JsonPrimitive(cleaned))
        }
      }

      if (update.clearUpiId) {
        put("upi_id", JsonNull)
      } else if (update.upiId != null) {
        put("upi_id", if (cleanedUpi == null) JsonNull else JsonPrimitive(cleanedUpi))
      }
    }

    return try {
      val domain = api.updateMyPreferences(payload).toDomain()
      preferencesState.value = domain
      AppResult.Success(domain)
    } catch (e: HttpException) {
      AppResult.Failure(mapHttpError(e))
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  override suspend fun clearAll(): AppResult<Unit> {
    preferencesState.value = ShopPreferences()
    return AppResult.Success(Unit)
  }

  private fun mapHttpError(exception: HttpException): AppError = when (exception.code()) {
    401, 403 -> AppError.Unauthorized
    422 -> AppError.Validation("upiId")
    else -> AppError.Unknown
  }
}
