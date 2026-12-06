package khatavaani.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.model.AppMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.modeDataStore: DataStore<Preferences> by preferencesDataStore(name = "khata_vaani_mode")

@Singleton
class DataStoreAppModeRepository @Inject constructor(
  @param:ApplicationContext private val context: Context,
) : AppModeRepository {

  private val modeKey = stringPreferencesKey("active_mode")

  @Volatile
  var currentMode: AppMode = AppMode.CLOUD
    private set

  override val activeMode: Flow<AppMode> = context.modeDataStore.data.map { prefs ->
    val resolved = when (prefs[modeKey]) {
      AppMode.LOCAL.name -> AppMode.LOCAL
      else -> AppMode.CLOUD
    }
    currentMode = resolved
    resolved
  }

  override suspend fun setMode(mode: AppMode) {
    currentMode = mode
    context.modeDataStore.edit { prefs ->
      prefs[modeKey] = mode.name
    }
  }
}
