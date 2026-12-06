package khatavaani.core.domain

import khatavaani.core.model.AppCapabilities

/**
 * Supplies the active data layer's capabilities to shared MVI/UI layers.
 */
interface CapabilitiesProvider {
  fun getCapabilities(): AppCapabilities
}
