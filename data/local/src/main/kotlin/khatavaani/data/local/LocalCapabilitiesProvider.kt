package khatavaani.data.local

import javax.inject.Inject
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.model.AppCapabilities

class LocalCapabilitiesProvider @Inject constructor() : CapabilitiesProvider {
  override fun getCapabilities(): AppCapabilities = AppCapabilities(
    modeName = "Local (Gemini + Drive)",
    usesCloudAccount = false,
    requiresGeminiApiKey = true,
    supportsDriveBackup = true,
  )
}
