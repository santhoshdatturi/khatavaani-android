import java.net.URI
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.khatavaani.android.compose)
  alias(libs.plugins.khatavaani.android.hilt)
}

val localProperties = Properties().apply {
  val propertiesFile = rootProject.file("local.properties")
  if (propertiesFile.exists()) {
    propertiesFile.inputStream().use { load(it) }
  }
}

fun resolveConfigProperty(vararg keys: String): String? {
  for (key in keys) {
    val candidate = (project.findProperty(key) as? String)?.takeIf { it.isNotBlank() }
      ?: localProperties.getProperty(key)?.takeIf { it.isNotBlank() }
      ?: System.getenv(key)?.takeIf { it.isNotBlank() }
    if (candidate != null) {
      return candidate.trim().removeSurrounding("\"").trim()
    }
  }
  return null
}

fun isBuildTypeRequested(buildTypeName: String): Boolean {
  val tasks = gradle.startParameter.taskNames
  if (tasks.isEmpty()) return false
  return tasks.any { it.contains(buildTypeName, ignoreCase = true) }
}

fun getValidatedUrl(
  vararg keys: String,
  propertyName: String,
  requireHttps: Boolean,
  environmentName: String,
): String {
  val rawCandidate = resolveConfigProperty(*keys)
  val isRequested = isBuildTypeRequested(environmentName)

  if (!isRequested) {
    if (rawCandidate.isNullOrBlank()) return "\"\""
    val isValid = try {
      val uri = URI(rawCandidate)
      val scheme = uri.scheme?.lowercase()
      val validScheme = if (requireHttps) scheme == "https" else (scheme == "http" || scheme == "https")
      validScheme && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
      false
    }
    return if (isValid) {
      val normalized = if (rawCandidate.endsWith("/")) rawCandidate else "$rawCandidate/"
      "\"$normalized\""
    } else {
      "\"\""
    }
  }

  val targetUrl = rawCandidate ?: throw GradleException(
    "[$environmentName] Missing $propertyName. Configure one of ${keys.toList()} " +
      "in local.properties, via -P project property, or as an environment variable.",
  )

  val uri = try {
    URI(targetUrl)
  } catch (e: Exception) {
    throw GradleException("[$environmentName] Malformed $propertyName '$targetUrl': ${e.message}")
  }

  val scheme = uri.scheme?.lowercase() ?: throw GradleException(
    "[$environmentName] Missing protocol scheme in $propertyName '$targetUrl'.",
  )

  if (requireHttps && scheme != "https") {
    throw GradleException(
      "[$environmentName] Insecure $propertyName '$targetUrl'. Release builds require 'https://'.",
    )
  } else if (!requireHttps && scheme != "http" && scheme != "https") {
    throw GradleException(
      "[$environmentName] Invalid protocol in $propertyName '$targetUrl'. Must start with 'http://' or 'https://'.",
    )
  }

  if (uri.host.isNullOrBlank()) {
    throw GradleException("[$environmentName] Missing host in $propertyName '$targetUrl'.")
  }

  val normalized = if (targetUrl.endsWith("/")) targetUrl else "$targetUrl/"
  return "\"$normalized\""
}

fun getConfigString(vararg keys: String): String {
  val value = resolveConfigProperty(*keys).orEmpty()
  return "\"${value.replace("\"", "\\\"")}\""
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

  buildFeatures {
    buildConfig = true
  }

  buildTypes {
    debug {
      isMinifyEnabled = false
      buildConfigField(
        "String",
        "API_BASE_URL",
        getValidatedUrl(
          "DEV_API_BASE_URL",
          "API_BASE_URL",
          propertyName = "API_BASE_URL",
          requireHttps = false,
          environmentName = "debug",
        ),
      )
      buildConfigField(
        "String",
        "CLERK_PUBLISHABLE_KEY",
        getConfigString("DEV_CLERK_PUBLISHABLE_KEY", "CLERK_PUBLISHABLE_KEY"),
      )
    }
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      buildConfigField(
        "String",
        "API_BASE_URL",
        getValidatedUrl(
          "PROD_API_BASE_URL",
          "API_BASE_URL",
          propertyName = "API_BASE_URL",
          requireHttps = true,
          environmentName = "release",
        ),
      )
      buildConfigField(
        "String",
        "CLERK_PUBLISHABLE_KEY",
        getConfigString("PROD_CLERK_PUBLISHABLE_KEY", "CLERK_PUBLISHABLE_KEY"),
      )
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
