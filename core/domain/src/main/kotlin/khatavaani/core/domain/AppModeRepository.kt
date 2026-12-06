package khatavaani.core.domain

import khatavaani.core.model.AppMode
import kotlinx.coroutines.flow.Flow

/**
 * Persists and observes the user's selected runtime mode (Cloud Managed vs Local BYOK).
 */
interface AppModeRepository {
  val activeMode: Flow<AppMode>
  suspend fun setMode(mode: AppMode)
}
