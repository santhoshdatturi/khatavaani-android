plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.khatavaani.android.compose)
  alias(libs.plugins.khatavaani.android.hilt)
}

android {
  namespace = "khatavaani"
  compileSdk = 37

  defaultConfig {
    applicationId = "in.khatavaani"
    minSdk = 26
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "/META-INF/DEPENDENCIES"
      excludes += "/META-INF/INDEX.LIST"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  implementation(projects.core.model)
  implementation(projects.core.domain)
  implementation(projects.core.mvi)
  implementation(projects.core.ui)
  implementation(projects.data.cloud)
  implementation(projects.data.local)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.datastore.preferences)
}
