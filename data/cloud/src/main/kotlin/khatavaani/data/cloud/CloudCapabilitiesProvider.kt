package khatavaani.data.cloud

import javax.inject.Inject
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.model.AppCapabilities

class CloudCapabilitiesProvider @Inject constructor() : CapabilitiesProvider {
  override fun getCapabilities(): AppCapabilities = AppCapabilities(
    modeName = "Cloud (Backend)",
    usesCloudAccount = true,
    requiresGeminiApiKey = false,
    supportsDriveBackup = false,
  )
}
