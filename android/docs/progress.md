# NaMoBo MVP Progress

## Completed
- Bilingual UI (`values/strings.xml` and `values-hi/strings.xml`) with Noto Sans and Noto Sans Devanagari fonts.
- Custom adaptive launcher icon, welcome/sleep/calm illustrations, and static launcher shortcut (`Start Kid Mode`).
- Pure-Kotlin adaptive engine (`com.example.engine.*`): config validation, level calculator, break scheduler, item selector, attempt policy, difficulty tracker, fun budget, read-aloud scorer, and Hindi/English `NumberParser` (0–100+).
- Content pack (`app/src/main/assets/content/pack.json`): 1,170 NCERT Class 1–5 bilingual items validated via `tools/content/validate_content.py` (0 errors).
- Data layer: Room database (17 entities, 5 DAOs, schema export enabled), DataStore preferences, `NamoboRepository`, and `SyncPayloadBuilder` (zero PII).
- Security: `PasskeyManager` (PBKDF2WithHmacSHA256, 100k iterations, random 16-byte salt, constant-time compare, exponential lockout).
- Kid Mode runtime: `PermissionHelper` (Usage Access, Overlay, Notifications, Microphone, Battery Optimization, brand detection), `UsageAggregator` (session-clamped, screen-off excluded, hour-split), `OverlayController`, `KidModeService` (`specialUse`), `WatchdogJobService`, and `BootReceiver`.
- Full Compose UI covering Onboarding (P01–P08), Permissions Wizard (P09), App Choices (P10), Parent Home/Reports/Level Details/Check-in/Settings/Privacy/Demo Panel/Session Summary (P11–P18), Passkey Gate (P19), and Kid Mode (K00–K03).
- `verifyForbiddenPermissions` Gradle task enforcing no SMS, Accessibility, Notification Listener, `QUERY_ALL_PACKAGES`, `AD_ID`, location, contacts, camera, call-log, phone-state, or storage permissions.
- Firebase Firestore rules, indexes, and setup guide prepared for pilot deployment.

## Pending Manual / Device Checks (No ADB or Emulator in Container)
- Verify Usage Access deep-link and live `UsageEvents` tracking on real Android 8–15 devices (Xiaomi/Redmi, Vivo, Oppo/Realme, Samsung).
- Verify `Display over other apps` overlays (O04 Not Allowed, O05 Night Rest, O06 Fun Budget Done, O03 Calm Pause) over YouTube/browser/games.
- Verify incoming call detection releases overlay and audio focus immediately.
- Verify offline Hindi/English TTS voices and `SpeechRecognizer` accuracy on noisy phones.
- Replace `[team phone and email]` placeholder in consent text (`values/strings.xml` and `values-hi/strings.xml`).
- Teacher review of draft NCERT content pack and Hindi wording before pilot distribution.
- Configure Firebase project in `asia-south2` (Delhi), upload `google-services.json`, and deploy `firebase/firestore.rules`.
- Back up upload keystore and complete Android developer verification before sharing outside pilot testing.
