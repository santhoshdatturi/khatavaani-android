# Khata Vaani Android — Agent Rules & Architecture Guide

Mandatory guidelines for AI agents and contributors working in `khatavaani-android`.

## 1. Identifiers & Naming

- **Application ID (Store / OS):** `in.khatavaani` (configured in `app/build.gradle.kts`).
- **Code Namespace & Packages:** `khatavaani.*` (avoids Kotlin's reserved `in` keyword in source files while keeping the `in.khatavaani` Play Store ID).
- **Base MVI Class:** `MVIViewModel<S : UiState, I : UiIntent, E : UiEffect>` in `:core:mvi`.

## 2. Multi-Module Folder Structure

```text
khatavaani-android/
├── build-logic/
│   └── convention/               # Gradle convention plugins (khatavaani.android.*, khatavaani.jvm.library)
├── gradle/
│   └── libs.versions.toml        # Centralized version catalog (AGP 9, Kotlin 2.3, Compose BOM, Hilt, Room, etc.)
├── core/
│   ├── model/                    # Pure Kotlin domain models (AppMode, AppCapabilities, AppError)
│   ├── domain/                   # Repository interfaces, UseCases, Hilt data qualifiers (@CloudData, @LocalData)
│   ├── mvi/                      # Base MVIViewModel + shared feature ViewModels, States, Intents, Effects
│   └── ui/                       # Shared Jetpack Compose UI, theme, Navigation 3, media/QR/chart helpers
├── data/
│   ├── cloud/                    # Cloud backend data layer (Retrofit/OkHttp, Clerk Auth, S3 presigned media)
│   └── local/                    # Local-first data layer (Room DB, direct Gemini REST via Ktor, Tink, Drive backup)
└── app/                          # Single Android application shell (in.khatavaani)
    └── src/main/kotlin/khatavaani/
        ├── KhataVaaniApplication.kt  # @HiltAndroidApp entry point
        ├── MainActivity.kt           # @AndroidEntryPoint Compose host
        ├── data/                     # DataStoreAppModeRepository & RuntimeCapabilitiesProvider
        └── di/                       # AppDataRouterModule (routes unqualified interfaces to @CloudData / @LocalData)
```

## 3. Architectural Boundaries

- **Strict Layer Isolation:** `:core:mvi` and `:core:ui` must **never** depend on `:data:cloud` or `:data:local`. All feature logic communicates strictly through `:core:domain` interfaces.
- **Dual Data Layer Wiring:**
  - `:data:cloud` binds its repository implementations with `@CloudData`.
  - `:data:local` binds its repository implementations with `@LocalData`.
  - `:app` provides unqualified bindings that route at runtime based on `AppMode` (`CLOUD` vs `LOCAL`) persisted in `DataStoreAppModeRepository`.
- **UI & Error Discipline:** Map all data/network failures to `AppError` in `:data:*` and render user-friendly copy in `:core:ui`. Never surface raw exception messages, stack traces, or internal IDs in the UI.

## 4. Build & Verification

Run from the root of `khatavaani-android`:

```powershell
# Assemble debug APK
.\gradlew.bat :app:assembleDebug --no-daemon

# Run unit tests across modules
.\gradlew.bat testDebugUnitTest --no-daemon
```
