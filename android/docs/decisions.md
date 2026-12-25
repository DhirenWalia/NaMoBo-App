# NaMoBo MVP Architecture Decisions

- **Namespace & Application ID**: Kept template `namespace = "com.example"` for R-class and source directory stability, with unique `applicationId = "com.aistudio.namobo.kptxwz"`, `minSdk = 26`, `versionCode = 1`, `versionName = "0.1.0-pilot"`.
- **Adaptive Engine Module**: Implemented as a pure-Kotlin package (`com.example.engine.*`) with zero `android.*` imports inside `:app` rather than a separate Gradle `:engine` subproject, avoiding plugin/version drift with AGP 9.1.1 and Kotlin 2.4.21 while keeping full JVM unit-testability.
- **Dependency Injection**: Simple constructor injection through `NamoboApp` instead of Hilt, keeping build times fast and avoiding uncached plugin downloads.
- **Background Watchdog**: Used built-in Android `JobScheduler` (`WatchdogJobService`, 15-minute periodic job) alongside `BootReceiver` and `KidModeService` (`foregroundServiceType="specialUse"`).
- **JSON Parsing**: Used Android's built-in `org.json` for `engine_config.json` and `pack.json` loading instead of adding the `kotlinx-serialization` Gradle plugin.
- **Local-First / Firebase Mode**: `google-services.json` is not present in this environment, so `BuildConfig.FIREBASE_ENABLED` is `false` and the app runs seamlessly in local-only mode. `SyncPayloadBuilder` enforces zero PII (omitting nickname, avatar, and parent name) for when Firebase is configured.
- **Forgot Passkey Recovery**: Uses `KeyguardManager.createConfirmDeviceCredentialIntent` (device PIN/pattern/biometric) with a family-code fallback dialog when no screen lock is configured.
- **Usage Access Handling**: Uses `AppOpsManager.unsafeCheckOpNoThrow` (API 29+) / `checkOpNoThrow` (API 26–28) with `OPSTR_GET_USAGE_STATS`, deep-links to `ACTION_USAGE_ACCESS_SETTINGS` with app-package and general fallback intents, refreshes on `ON_RESUME`, and surfaces granted vs. missing state clearly in Onboarding (P09), Settings, and Parent Home banner.
- **Signing Configs**: Preserved AI Studio's default `signingConfigs` (`release` and `debugConfig`) in `app/build.gradle.kts` untouched.
