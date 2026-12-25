# Firebase Setup Guide (NaMoBo Pilot)

NaMoBo runs cleanly in local-only mode without `google-services.json`. To enable pilot cloud sync:

1. Create a Firebase project in the **Google Cloud Console / Firebase Console**.
2. Enable **Firestore Database** in region **`asia-south2` (Delhi, India)** so pilot data stays in India.
3. Enable **Firebase Authentication** (Anonymous sign-in for pilot device tokens, bound to pilot family codes via admin script — never exposing PII).
4. Enable **Firebase App Check** (Play Integrity for release, Debug provider for pilot testing).
5. Register the Android app with package name `com.aistudio.namobo.kptxwz` and download `google-services.json` into `app/google-services.json`.
6. Deploy rules and indexes:
   ```bash
   firebase deploy --only firestore:rules,firestore:indexes
   ```
7. Verify zero PII in uploaded documents: `SyncPayloadBuilder` never includes `nickname`, `avatarId`, `parentName`, `relationship`, passkeys, audio, or speech transcripts.
8. For deletion requests (`Privacy -> Delete all NaMoBo data`), remove records from Firestore within 7 days using `tools/admin/process_deletions.py`.
