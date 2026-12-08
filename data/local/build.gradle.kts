plugins {
  alias(libs.plugins.khatavaani.android.library)
  alias(libs.plugins.khatavaani.android.hilt)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "khatavaani.data.local"
}

dependencies {
  implementation(projects.core.model)
  implementation(projects.core.domain)

  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.fuzzywuzzy)

  // Room (Local Ledger Source of Truth)
  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  ksp(libs.room.compiler)

  // Direct Gemini API Client
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.content.negotiation)
  implementation(libs.ktor.serialization.kotlinx.json)

  // Encrypted API Key Storage
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.tink.android)

  // Google Drive Backup & Auth
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.google.identity.googleid)
  implementation(libs.google.api.client.android)
  implementation(libs.google.api.services.drive)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
