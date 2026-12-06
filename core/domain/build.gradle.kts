plugins {
  alias(libs.plugins.khatavaani.jvm.library)
}

dependencies {
  api(projects.core.model)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.hilt.core)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
