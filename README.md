# NaMoBo

Screen time with small learning breaks, for children in Classes 1 to 5.

NaMoBo pauses a child's videos for one short question, reads it aloud in a warm, natural voice, and sends them back with stars. Parents get a simple weekly page.

This website introduces the project, lets anyone try a demo, links to the Android app, and shows parents how their child is doing.

- **Demo:** open `/try` for a pretend phone with a real break inside it. No sign-up.
- **Live app:** https://na-mo-bo-app.vercel.app
- **Android app:** [download NaMoBo 1.0.0](https://github.com/DhirenWalia/NaMoBo-App/raw/app-v1.0.0/NaMoBo.apk) (Android 8 and newer). The code is in `android/`, native Kotlin. It does the same thing over the child's real apps. A parent can link it to the parent page with a code; it then sends daily totals, never names or app names. English only, and it never asks for the microphone. Hindi and Reading Lab are finished but hidden for this release (`Features.kt`).

To build it you need Java 17 and the Android SDK (platform 37.0):

```bash
cd android
./gradlew :app:assembleDebug -PconvexSiteUrl=https://YOUR-DEPLOYMENT.convex.site
```


## What's here

| Page | What it does |
|---|---|
| `/` | What NaMoBo is, how it works, and where to get the app |
| `/try` | One-minute trial: watch a cartoon, answer a break, meet a blocked app |
| `/play` | The child's screen: questions read aloud, tap to answer, earn stars |
| `/parent` | Behind a PIN: weekly numbers, weekly note, settings, phone linking, delete everything |
| `/setup` | Create a family with up to three children |

## How the partners are used

| Partner | Use | Status |
|---|---|---|
| **Convex** | Database, live updates, answer checking, PIN lockout, phone linking API, clean-up job | Working |
| **Mastra** | Agent that reads a child's weekly totals through a tool and writes the parent's note | Working in tests with a stand-in model. Needs `COACH_MODEL` and a provider key; until then built-in rules write the note, and the page says so |
| **Sentry** | Error reports with user, request and history details removed | Wired in. Off until `NEXT_PUBLIC_SENTRY_DSN` is set |

## Privacy

- No names, voices, locations or messages are stored. Nicknames stay in the browser.
- The website never uses the microphone. The voice is a set of recordings shipped with the site. If one can't load, the browser's own voice is the backup.
- The coach sees weekly totals only.
- Families are opened by a random key kept in the browser. Only its hash is stored.

## Run it

Needs Node 22.13 or newer.

```bash
cd web
npm install
CONVEX_AGENT_MODE=anonymous npx convex dev   # local backend, no account needed; keep it running
npm run dev                                  # in a second terminal, then open http://localhost:3000
```

Tests: `npm test`. Optional settings are listed in `web/.env.example`.

## The voice

Every line was recorded once, on a laptop, with the open [Kokoro](https://huggingface.co/hexgrad/Kokoro-82M) voice model (Apache 2.0). Playing the files costs nothing and needs no key. After changing any question, record the new lines; finished ones are skipped, and a test fails if one is missing:

```bash
cd voice
npm install
node record.mjs web            # Node 22.18 or newer; downloads the 92 MB model the first time
node app-lines.mjs --write     # after changing the app's questions: works out what to say for each
node record.mjs app            # then records the app's lines
```

## Keeping it free

- Voice, demo and answer checking call no paid service.
- The coach writes at most one note per child per day and 100 a day for the whole site, then falls back to the free built-in rules. It costs nothing until you add a model key.

## Known limits

- There is no PIN reset and no way to move a family to another browser yet.
- English only. The voice has an American accent; the free model has no Indian English voice.
- Questions were written for this project and still need a teacher's review.
