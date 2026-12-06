package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.LocalData
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

@Singleton
class RuntimeSettingsRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudSettingsRepository: SettingsRepository,
  @param:LocalData private val localSettingsRepository: SettingsRepository,
) : SettingsRepository {

  private fun delegateFor(mode: AppMode): SettingsRepository = when (mode) {
    AppMode.CLOUD -> cloudSettingsRepository
    AppMode.LOCAL -> localSettingsRepository
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observePreferences(): Flow<ShopPreferences> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observePreferences()
    }

  override suspend fun refreshPreferences(): AppResult<ShopPreferences> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).refreshPreferences()
  }

  override suspend fun updatePreferences(update: ShopPreferencesUpdate): AppResult<ShopPreferences> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).updatePreferences(update)
  }

  override suspend fun clearAll(): AppResult<Unit> {
    val mode = appModeRepository.activeMode.first()
    return delegateFor(mode).clearAll()
  }
}
