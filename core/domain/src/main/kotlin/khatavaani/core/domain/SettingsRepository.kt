package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import kotlinx.coroutines.flow.Flow

/**
 * Observes and updates shopkeeper preferences (language, shop info, UPI ID, voice consent, onboarding).
 */
interface SettingsRepository {
  fun observePreferences(): Flow<ShopPreferences>
  suspend fun refreshPreferences(): AppResult<ShopPreferences>
  suspend fun updatePreferences(update: ShopPreferencesUpdate): AppResult<ShopPreferences>
  suspend fun clearAll(): AppResult<Unit>
}
