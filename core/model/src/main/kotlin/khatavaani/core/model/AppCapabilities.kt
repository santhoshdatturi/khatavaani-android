package khatavaani.core.model

import kotlinx.serialization.Serializable

/**
 * Describes runtime capabilities provided by the active data module.
 * Shared MVI and UI layers read this to adapt onboarding and settings
 * without branching on build flavors or concrete data implementations.
 */
@Serializable
data class AppCapabilities(
  val modeName: String,
  val usesCloudAccount: Boolean,
  val requiresGeminiApiKey: Boolean,
  val supportsDriveBackup: Boolean,
)
