package khatavaani.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Provider
import javax.inject.Singleton
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.SupportedLanguage
import khatavaani.core.model.UpiValidator
import khatavaani.data.local.db.KhataVaaniDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class LocalSettingsRepository @Inject constructor(
  @param:Named("local_settings_datastore") private val dataStore: DataStore<Preferences>,
  private val databaseProvider: Provider<KhataVaaniDatabase>?,
) : SettingsRepository {

  constructor(dataStore: DataStore<Preferences>) : this(dataStore, null)

  private object Keys {
    val shopName = stringPreferencesKey("shop_name")
    val upiId = stringPreferencesKey("upi_id")
    val preferredLanguage = stringPreferencesKey("preferred_language")
    val voiceConsent = booleanPreferencesKey("voice_consent")
    val isOnboarded = booleanPreferencesKey("is_onboarded")
  }

  override fun observePreferences(): Flow<ShopPreferences> = dataStore.data
    .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
    .map { prefs -> prefs.toShopPreferences() }

  override suspend fun refreshPreferences(): AppResult<ShopPreferences> = try {
    AppResult.Success(observePreferences().first())
  } catch (e: IOException) {
    AppResult.Failure(AppError.StorageFailure)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  override suspend fun updatePreferences(update: ShopPreferencesUpdate): AppResult<ShopPreferences> {
    val cleanedUpi = update.upiId?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanedUpi != null && !UpiValidator.isValid(cleanedUpi)) {
      return AppResult.Failure(AppError.Validation("upiId"))
    }

    return try {
      val updatedPrefs = dataStore.edit { prefs ->
        val incomingShopName = update.shopName
        if (update.clearShopName) {
          prefs.remove(Keys.shopName)
        } else if (incomingShopName != null) {
          val cleanedShop = incomingShopName.trim().replace(Regex("\\s+"), " ")
          if (cleanedShop.isEmpty()) {
            prefs.remove(Keys.shopName)
          } else {
            prefs[Keys.shopName] = cleanedShop
          }
        }

        if (update.clearUpiId) {
          prefs.remove(Keys.upiId)
        } else if (update.upiId != null) {
          if (cleanedUpi == null) {
            prefs.remove(Keys.upiId)
          } else {
            prefs[Keys.upiId] = cleanedUpi
          }
        }

        update.preferredLanguage?.let { lang ->
          prefs[Keys.preferredLanguage] = lang.code
        }
        update.voiceConsent?.let { consent ->
          prefs[Keys.voiceConsent] = consent
        }
        update.isOnboarded?.let { onboarded ->
          prefs[Keys.isOnboarded] = onboarded
        }
      }
      AppResult.Success(updatedPrefs.toShopPreferences())
    } catch (e: IOException) {
      AppResult.Failure(AppError.StorageFailure)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  override suspend fun clearAll(): AppResult<Unit> = try {
    dataStore.edit { prefs -> prefs.clear() }
    databaseProvider?.let { provider ->
      withContext(Dispatchers.IO) {
        provider.get().clearAllTables()
      }
    }
    AppResult.Success(Unit)
  } catch (e: IOException) {
    AppResult.Failure(AppError.StorageFailure)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  private fun Preferences.toShopPreferences(): ShopPreferences = ShopPreferences(
    shopName = this[Keys.shopName],
    upiId = this[Keys.upiId],
    preferredLanguage = SupportedLanguage.fromCode(this[Keys.preferredLanguage]),
    voiceConsent = this[Keys.voiceConsent] ?: false,
    isOnboarded = this[Keys.isOnboarded] ?: false,
  )
}
