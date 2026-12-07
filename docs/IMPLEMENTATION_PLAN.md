# Khata Vaani Android — Feature-by-Feature Implementation Plan

> **Agent Handoff Guide:** Read [AGENTS.md](../AGENTS.md) and [README.md](../README.md) first. Implement **one feature at a time** as a vertical slice:
> 1. Shared contracts & MVI/UI (`:core:model`, `:core:domain`, `:core:mvi`, `:core:ui`)
> 2. Local-first implementation (`:data:local`) + unit tests + emulator verification
> 3. Cloud implementation (`:data:cloud` talking to `../kathavaani-backend` `/v1/...`) + end-to-end verification

---

## Global Rules for Every Feature

- **No cross-layer leaks:** `:core:mvi` and `:core:ui` must only import `:core:model` and `:core:domain`. Never import Room, Retrofit, Ktor, Clerk, or Google Drive in `:core:*`.
- **Hilt qualifier routing:** Bind `:data:cloud` implementations with `@CloudData` and `:data:local` implementations with `@LocalData`. Wire runtime delegation in `:app` (`khatavaani.di.AppDataRouterModule`) based on `AppMode` (`CLOUD` vs `LOCAL`).
- **Error mapping:** Catch and map all exceptions in `:data:*` to `AppError` (`:core:model`). Render user-friendly copy in `:core:ui`—never expose raw exception messages, stack traces, or internal IDs.
- **Verification after each slice:**
  1. `.\gradlew.bat :app:assembleDebug testDebugUnitTest --no-daemon`
  2. `android run` on emulator/device, then inspect with `android layout` and `android screen capture`.

---

## Feature 1: Onboarding, Mode Switch & Shop Preferences [Done]

**Goal:** Persist active mode (`CLOUD` / `LOCAL`), language (13 supported languages), Shop & UPI details, voice recording consent, and auth/API key state.

### 1.1 Shared (`:core:*`) [x]
- `:core:model`: `ShopPreferences` (`shopName`, `upiId`, `preferredLanguage`, `voiceConsent`, `isOnboarded`), `SupportedLanguage` enum/table (matching `kathavaani-frontend` / `kathavaani-backend`), `AuthStatus`.
- `:core:domain`: `SettingsRepository` (`observePreferences()`, `updatePreferences(...)`), `AuthSessionRepository` (`observeAuthStatus()`, `signOut()`).
- `:core:mvi`: `OnboardingViewModel` & `SettingsViewModel` extending `MVIViewModel`.
- `:core:ui`: `OnboardingScreen` (mode picker + auth/API-key slot) and `SettingsScreen` (renders Clerk account card when `capabilities.usesCloudAccount`, or Gemini API Key + Drive Backup card when `capabilities.requiresGeminiApiKey`).

### 1.2 Local (`:data:local`) [x]
- `LocalSettingsRepository`: Persist `ShopPreferences` in DataStore Preferences.
- `ApiKeyStore`: Encrypt and store the user's Gemini API key using **Tink** + DataStore Preferences.
- `LocalAuthSessionRepository`: Authenticated once a non-empty Gemini API key is saved.

### 1.3 Cloud (`:data:cloud`) [x]
- Initialize **Clerk Android SDK** (`clerk-android-api`) + `AuthTokenInterceptor` for OkHttp.
- `CloudSettingsRepository`: Retrofit `GET /v1/me/preferences` and `PATCH /v1/me/preferences`.

---

## Feature 2: Customer & Supplier Ledger (List, Search, Create, Aliases) [Done]

**Goal:** Manage customers and suppliers, search across name/alias/phone, and create parties.

### 2.1 Shared (`:core:*`) [x]
- `:core:model`: `Party`, `PartyType` (`CUSTOMER`, `SUPPLIER`), `PartyAlias`, `NewPartyInput`.
- `:core:domain`: `LedgerRepository` (`observeParties(type, query)`, `createParty(...)`, `addAlias(...)`), `PartyFuzzyMatcher` (pure Kotlin fuzzy matching).
- `:core:mvi` & `:core:ui`: `LedgerViewModel` + `LedgerScreen` (Customer/Supplier tabs, search bar, add-party bottom sheet/dialog).

### 2.2 Local (`:data:local`) [x]
- Room database `KhataVaaniDatabase` with `PartyEntity`, `PartyAliasEntity`, and `PartyDao` (`Flow<List<PartyWithAliases>>`).

### 2.3 Cloud (`:data:cloud`) [x]
- Retrofit endpoints matching `kathavaani-backend`: `/v1/customers` and `/v1/suppliers` (list, search, create, alias management).

---

## Feature 3: Party Detail, Manual Transactions & History [Done]

**Goal:** Record credit/payment entries, compute party balances, and view chronological ledger history.

### 3.1 Shared (`:core:*`) [x]
- `:core:model`: `Transaction`, `TransactionDirection` (`CREDIT_GIVEN`, `PAYMENT_RECEIVED`, `CREDIT_RECEIVED`, `PAYMENT_MADE`), `NewTransactionInput`.
- `:core:domain`: `TransactionRepository` (`observePartyTransactions(partyId)`, `observeHistory()`, `addTransaction(...)`).
- `:core:mvi` & `:core:ui`: `PartyDetailViewModel`, `HistoryViewModel`, `PartyDetailScreen` (balance header + entry list + manual entry dialog), `HistoryScreen`.

### 3.2 Local (`:data:local`) [x]
- Room `TransactionEntity` + `TransactionDao` using `@Transaction` for atomic entry creation and balance queries.

### 3.3 Cloud (`:data:cloud`) [x]
- Retrofit `/v1/transactions/customer`, `/v1/transactions/supplier`, and `/v1/transactions`.

---

## Feature 4: Voice-First Entry & Audio Note Playback [Done]

**Goal:** Record multilingual voice commands, extract structured party/transaction entries, confirm & save, and play back audio notes.

### 4.1 Shared (`:core:*`) [x]
- `:core:model`: `VoiceAction`, `VoiceParseResult`, `VoiceBatchItemDraft`, `VoicePartyDetailsDraft`.
- `:core:domain`: `VoiceRepository` (`parseGlobalVoice`, `parsePartyVoice`, `parsePartyFormVoice`), `MediaRepository` (`saveAudioNote`, `resolveAudioUrl`).
- `:core:mvi` & `:core:ui`: `VoiceViewModel`, `AudioRecorderController` (`MediaRecorder` AAC/M4A), `FloatingVoiceButton` + `VoiceReviewDialog`, and **Media3 ExoPlayer** `VoiceNotePlayer` in `HistoryScreen` / `PartyDetailScreen`.

### 4.2 Local (`:data:local`) [x]
- Persist recorded audio files in `context.filesDir/audio/`.
- Read existing parties/aliases from Room as prompt context, call **Gemini `generateContent` REST** via Ktor with the Tink-encrypted API key and structured JSON `responseMimeType`, and resolve matched parties using `PartyFuzzyMatcher`.

### 4.3 Cloud (`:data:cloud`) [x]
- Multipart upload to `/v1/voice`, `/v1/voice/customers/{id}`, `/v1/voice/suppliers/{id}`, `/v1/voice/party`, and `/v1/files` (S3 presigned URL upload/download).

---

## Feature 5: UPI QR Code & Multilingual Payment Reminders

**Goal:** Generate scannable UPI QR codes, launch UPI apps, and draft/share multilingual payment reminders.

### 5.1 Shared (`:core:*`)
- `:core:model`: `ReminderDraft`.
- `:core:domain`: `ReminderRepository` (`draftReminder(partyId, languageCode)`), `UpiUriBuilder` (`upi://pay?pa=...&pn=...&am=...&cu=INR`).
- `:core:ui`: **ZXing** QR bitmap composable, Android `Intent` launchers for `upi://pay` and WhatsApp/Share sheet, and reminder preview/edit sheet in `PartyDetailScreen`.

### 5.2 Local (`:data:local`)
- Call Gemini REST via Ktor using the shopkeeper's preferred language, shop name, UPI ID, and party balance.

### 5.3 Cloud (`:data:cloud`)
- Retrofit `POST /v1/reminders/draft`.

---

## Feature 6: Dashboard & Cashflow Analytics

**Goal:** Display receivables/payables KPIs, daily cashflow bar chart, and top parties.

### 6.1 Shared (`:core:*`)
- `:core:model`: `DashboardSummary`, `DailyCashflowPoint`.
- `:core:domain`: `DashboardRepository` (`observeDashboard()`).
- `:core:mvi` & `:core:ui`: `DashboardViewModel` + `DashboardScreen` (KPI cards, **Vico** bar chart, receivables vs. payables breakdown, top parties).

### 6.2 Local (`:data:local`)
- SQL aggregation queries in `TransactionDao` and `PartyDao`.

### 6.3 Cloud (`:data:cloud`)
- Retrofit `GET /v1/dashboard`.

---

## Feature 7: Google Drive Backup & Restore (Local Mode Only)

**Goal:** WhatsApp-style backup and restore of the local Room database and `filesDir` media to Google Drive `appDataFolder`.

### 7.1 Shared (`:core:*`)
- `:core:domain`: `BackupRepository` (`observeBackupStatus()`, `backupNow()`, `restoreLatest()`), `BackupStatus`.
- `:core:ui`: Backup & Restore section in `SettingsScreen` (visible only when `capabilities.supportsDriveBackup == true`).

### 7.2 Local (`:data:local`)
- **Credential Manager** Google Sign-In + **Google Drive API** (`appDataFolder` zip upload/restore) + **WorkManager** scheduled Wi-Fi backup worker.

### 7.3 Cloud (`:data:cloud`)
- No-op binding (Cloud mode persists directly to PostgreSQL + S3).
