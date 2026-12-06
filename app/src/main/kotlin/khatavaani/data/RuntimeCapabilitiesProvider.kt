package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.LocalData
import khatavaani.core.model.AppCapabilities
import khatavaani.core.model.AppMode

/**
 * Routes capability lookups to the currently selected data layer without exposing
 * concrete Cloud/Local implementations to MVI or UI layers.
 */
@Singleton
class RuntimeCapabilitiesProvider @Inject constructor(
  private val appModeRepository: DataStoreAppModeRepository,
  @param:CloudData private val cloudCapabilities: CapabilitiesProvider,
  @param:LocalData private val localCapabilities: CapabilitiesProvider,
) : CapabilitiesProvider {

  override fun getCapabilities(): AppCapabilities = when (appModeRepository.currentMode) {
    AppMode.CLOUD -> cloudCapabilities.getCapabilities()
    AppMode.LOCAL -> localCapabilities.getCapabilities()
  }
}
