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

## 3. Architectural & MVI Boundaries

- **Strict Layer Isolation:** `:core:mvi` and `:core:ui` must **never** depend on `:data:cloud` or `:data:local`. All feature logic communicates strictly through `:core:domain` interfaces.
- **Dual Data Layer Wiring:**
  - `:data:cloud` binds its repository implementations with `@CloudData`.
  - `:data:local` binds its repository implementations with `@LocalData`.
  - `:app` provides unqualified bindings that route at runtime based on `AppMode` (`CLOUD` vs `LOCAL`) persisted in `DataStoreAppModeRepository`.
- **1:1 Screen-to-ViewModel & Strict UDF:** Each screen has a dedicated `MVIViewModel`, `@Immutable` / immutable `UiState`, sealed `UiIntent`, and sealed `UiEffect`. Always collect UI state with `collectAsStateWithLifecycle()`, never bare `collectAsState()`.
- **Navigation Compose (`NavHost`) & Screen Isolation:** Use `androidx.navigation:navigation-compose` (`NavHost`, `rememberNavController`, type-safe `@Serializable` routes) matching `oxian-android`: an outer `NavHost` for top-level destinations (`Main`, `PartyDetail`, etc.) with `Spring.DampingRatioNoBouncy` / `Spring.StiffnessMediumLow` transitions, and an inner `NavHost` for bottom-bar tabs using `popUpTo(findStartDestination().id) { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`. Each detail route gets its own `NavBackStackEntry` (`hiltViewModel()` is destroyed on pop) and its own `Scaffold(topBar = { TopAppBar(...) })`—never nest a screen with its own `TopAppBar` inside an outer `Scaffold`'s `innerPadding`, or status-bar insets will double.
- **No Domain Pollution & Zero Dead Code:** ViewModels only inject dependencies needed for their own flow. Immediately purge unused imports, parameters, callbacks, and dead code. Apply fixes systemically across all affected files.
- **Error Discipline:** Map all data/network failures to `AppError` in `:data:*` and render user-friendly copy in `:core:ui`. Never surface raw exception messages, stack traces, or internal IDs in the UI.

## 4. Theme, Color & UI Guidelines

- **Semantic Color Tokens Only:** Never hardcode colors (`Color(0xFF...)`, `Color.White`) in screens or components. Always reference `MaterialTheme.colorScheme.*` or `KhataVaaniTheme.colors.*`.
- **3-Tier Surface Hierarchy:**
  - `MaterialTheme.colorScheme.background` for base screen backgrounds and transparent `TopAppBar`s.
  - `MaterialTheme.colorScheme.surface` (`KhataVaaniTheme.colors.card`) for cards, dialogs, and navigation bars.
  - `MaterialTheme.colorScheme.surfaceVariant` / `primaryContainer` (`KhataVaaniTheme.colors.accent` / `muted`) for raised/highlighted states and active indicators.
- **Token Pairing Discipline:** Never use `on*` tokens (e.g. `onSurface`) as background colors, and never use surface tokens as text colors. Use `onBackground` / `onSurface` for primary text and `onSurfaceVariant` for muted/secondary text.
- **Icons:** Use Lucide Compose (`com.composables:icons-lucide-cmp`) matching `kathavaani-frontend`. Use `Lucide.BookOpen` for Ledger navigation.
- **Typography:** Use `Figtree` (`MaterialTheme.typography`) for all headings and currency/rupee amounts (`fontFeatureSettings = "tnum"`). Never use monospace fonts for `₹` amounts or uppercase monospace for section headers.
- **Flat, Unnested Layout & Clean Bars:** Never nest cards inside cards, and avoid divider lines on `TopAppBar` and `NavigationBar`. Use WhatsApp-style full-width rows separated by `HorizontalDivider(color = KhataVaaniTheme.colors.border, modifier = Modifier.padding(horizontal = 16.dp))` (spanning across avatars without touching screen edges), and native Material 3 `PrimaryTabRow` for tab switching.
- **Consistent Radius & Mobile Targets:** Use unified `KhataVaaniShapes` (`8.dp` / `10.dp`) across controls, dialogs, and buttons, with `>= 48.dp` touch targets.
- **Fully Round Single-Icon Controls:** All single-icon-only buttons and icon badges (such as FABs, `IconButton`s, icon-only `OutlinedButton`s, and single-icon dialog header badges) must be fully round using `CircleShape`.
- **Form Inputs & Labels:** Always keep `OutlinedTextField` floating `label = { Text(...) }` and leading icons (`leadingIcon = { Icon(...) }`) intact. Do not embed `₹` in amount field labels when a `Lucide.IndianRupee` leading icon is shown. Set `singleLine = true` and appropriate `ImeAction` (`Next` / `Done`) for single-line fields. `isError` is strictly for field validation, never network/server errors.
- **Feedback & Destructive Actions:** Display temporary status/error messages via `TopToastHost` at the top of the screen (never inline banners that jump the layout). Always require confirmation dialogs before removing keys or switching runtime mode (which must also clear saved keys and local storage).

## 5. Build & Verification

Run from the root of `khatavaani-android`:

```powershell
# Assemble debug APK
.\gradlew.bat :app:assembleDebug --no-daemon

# Run unit tests across modules
.\gradlew.bat testDebugUnitTest --no-daemon
```
