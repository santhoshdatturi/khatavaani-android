# Khata Vaani Android

Native Android client for **Khata Vaani**, a voice-first digital credit (_khata_) ledger for shopkeepers with a shared MVI core and a runtime-switchable data layer supporting both **Cloud** (managed backend) and **Local** (on-device + own Gemini key + Drive backup) modes.

## Architecture

Single Android app (`in.khatavaani`) built as a multi-module Gradle project with compiler-enforced layer boundaries:

```text
khatavaani-android/
├── build-logic/convention/   # Shared Gradle convention plugins
├── gradle/libs.versions.toml # Centralized version catalog
├── core/
│   ├── model/                # Pure Kotlin domain models (AppMode, AppCapabilities, AppError)
│   ├── domain/               # Repository interfaces & Hilt data qualifiers (@CloudData, @LocalData)
│   ├── mvi/                  # Base MVIViewModel + shared feature ViewModels, States, Intents, Effects
│   └── ui/                   # Jetpack Compose screens, Material 3 theme, Navigation 3, media/QR/charts
├── data/
│   ├── cloud/                # Cloud backend layer (FastAPI via Retrofit/OkHttp, Clerk Auth, S3)
│   └── local/                # Local-first layer (Room DB, direct Gemini REST via Ktor, Tink, Drive backup)
└── app/                      # App shell, Hilt root, DataStore mode store & runtime data router
```

## Tech Stack

- **Language & Build:** Kotlin 2.3.20, AGP 9.0.1, Gradle 9.1.0, KSP 2.3.6, `minSdk` 26, `compileSdk` / `targetSdk` 37
- **UI & Navigation:** Jetpack Compose (BOM `2026.03.01`), Material 3, Navigation 3, Coil 3, Media3 ExoPlayer, ZXing, Vico
- **Architecture & DI:** MVI (`MVIViewModel` with `StateFlow` + `Channel`), Hilt (`2.60.1`)
- **Cloud Data Layer (`:data:cloud`):** Retrofit, OkHttp, Kotlinx Serialization, Clerk Android SDK
- **Local Data Layer (`:data:local`):** Room, Ktor Client (OkHttp), DataStore Preferences, Tink, WorkManager, Credential Manager, Google Drive API

## Setup & Run

Run all commands from `khatavaani-android/`:

```powershell
# Assemble the debug APK
.\gradlew.bat :app:assembleDebug --no-daemon

# Run unit tests
.\gradlew.bat testDebugUnitTest --no-daemon

# Run on a connected device or emulator via Android CLI
android run
```
