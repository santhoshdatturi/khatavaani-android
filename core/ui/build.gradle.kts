plugins {
  alias(libs.plugins.khatavaani.android.library)
  alias(libs.plugins.khatavaani.android.compose)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "khatavaani.core.ui"
}

dependencies {
  api(projects.core.model)
  api(projects.core.mvi)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)

  // Navigation 3
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
  implementation(libs.androidx.hilt.navigation.compose)

  // Media, QR, Images & Charts
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.zxing.core)
  implementation(libs.vico.compose.m3)

  testImplementation(libs.junit)
}
