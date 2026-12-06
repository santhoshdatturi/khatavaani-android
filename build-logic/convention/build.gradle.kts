plugins {
  `kotlin-dsl`
}

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  compileOnly(libs.android.gradlePlugin)
  compileOnly(libs.kotlin.gradlePlugin)
  compileOnly(libs.compose.gradlePlugin)
  compileOnly(libs.ksp.gradlePlugin)
}

gradlePlugin {
  plugins {
    register("androidLibrary") {
      id = "khatavaani.android.library"
      implementationClass = "khatavaani.buildlogic.AndroidLibraryConventionPlugin"
    }
    register("androidCompose") {
      id = "khatavaani.android.compose"
      implementationClass = "khatavaani.buildlogic.AndroidComposeConventionPlugin"
    }
    register("androidHilt") {
      id = "khatavaani.android.hilt"
      implementationClass = "khatavaani.buildlogic.AndroidHiltConventionPlugin"
    }
    register("jvmLibrary") {
      id = "khatavaani.jvm.library"
      implementationClass = "khatavaani.buildlogic.JvmLibraryConventionPlugin"
    }
  }
}
