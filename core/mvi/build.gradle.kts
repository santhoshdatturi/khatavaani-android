plugins {
  alias(libs.plugins.khatavaani.android.library)
  alias(libs.plugins.khatavaani.android.hilt)
}

android {
  namespace = "khatavaani.core.mvi"
}

dependencies {
  api(projects.core.model)
  api(projects.core.domain)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
