plugins {
  alias(libs.plugins.khatavaani.android.library)
  alias(libs.plugins.khatavaani.android.hilt)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "khatavaani.data.cloud"
}

dependencies {
  implementation(projects.core.model)
  implementation(projects.core.domain)

  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.serialization.json)

  // FastAPI REST & S3 Presigned Transfers
  implementation(libs.retrofit.core)
  implementation(libs.retrofit.kotlin.serialization)
  implementation(libs.okhttp.core)
  implementation(libs.okhttp.logging)

  // Clerk Auth
  implementation(libs.clerk.android.api)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
