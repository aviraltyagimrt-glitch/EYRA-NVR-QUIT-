# EYRA — Executive Intelligence and Reminder Assistant

## 1. System Architecture
EYRA is built as a native Kotlin + Jetpack Compose Android application backed by a zero-trust serverless Firebase architecture:

- **Frontend (`com.example.ui.*`)**: Jetpack Compose + Material 3 dark-first interface (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), adaptive `NavigationBar` / `NavigationRail`, and live English/Hindi (`en`/`hi`) localization.
- **Authentication (`com.example.ui.auth`)**: Firebase Authentication with Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` + `GetGoogleIdOption`), gating all Firestore reads/writes behind an authenticated `uid`.
- **Notification Ingestion Pipeline (`com.example.ingestion`)**:
  - `EyraNotificationListener` (`NotificationListenerService`)
  - `AppIdentifier` (WhatsApp, Gmail, SMS, Instagram, supported messengers)
  - `MessageExtractor` (handles single messages, `MessagingStyle` bundles, `EXTRA_BIG_TEXT`, and hidden previews)
  - `MessageNormalizer` (unified ISO-8601 schema)
  - `MessageFilter` (respects `EyraPreferences.monitoringPaused` and per-app switches; drops ongoing/call/media noise)
  - `MessageDeduplicator` (SHA-256 hash window backed by Room `CapturedNotificationEntity`)
- **AI Intelligence Engine (`com.example.ai.EyraAiEngine`)**:
  - Uses **Firebase AI Logic** (`Firebase.ai`, `gemini-3.8-flash`) secured via **Firebase App Check** (no API keys stored in the APK).
  - Structured JSON output (`Schema.obj(...)`) classifies messages, extracts tasks, distinguishes explicit vs. suggested/hypothetical/historical/uncertain deadlines, and detects opportunities.
  - Streaming conversational assistant (`generateContentStream()`) grounded strictly in the user's authorized messages, reminders, and opportunities.
- **Database (`firebase-blueprint.json`, `firestore.rules`, `com.example.data.remote.EyraRepository`)**:
  - Per-user isolated Firestore collections under `/users/{userId}/...` (`messages`, `reminders`, `opportunities`, `connectedApps`, `assistantMessages`).
  - Local Room buffer (`EyraLocalDatabase`) + `DataStore` preferences (`EyraPreferences`).
- **Smart Reminders (`com.example.reminders`)**:
  - User-approval-first AI suggested reminders + manual reminders scheduled via `AlarmManager` (`ReminderScheduler`, `ReminderReceiver`, `BootReceiver`).

## 2. Verification & Testing
- **Firestore Security Rules**: Tested against the local Firestore emulator via:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- **Android Build & Robolectric Tests**:
  ```bash
  gradle :app:compileDebugKotlin
  gradle :app:testDebugUnitTest
  gradle :app:assembleDebug
  ```
