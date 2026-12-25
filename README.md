# NaMoBo

Screen time with small learning breaks, for children in Classes 1 to 5.

NaMoBo pauses a child's videos for one short question, reads it aloud in a warm, natural voice, and sends them back with stars. Parents get a simple weekly page.

This website introduces the project, lets anyone try a demo, links to the Android app, and shows parents how their child is doing.

- **Demo:** open `/try` for a pretend phone with a real break inside it. No sign-up.
- **Live app:** https://na-mo-bo-app.vercel.app
- **Android app:** [download NaMoBo 1.0.1](https://github.com/DhirenWalia/NaMoBo-App/raw/app-v1.0.1/NaMoBo.apk) (Android 8 and newer). The code is in `android/`, native Kotlin. It does the same thing over the child's real apps. A parent can link it to the parent page with a code; it then sends daily totals, never names or app names. English only, and it never asks for the microphone. Hindi and Reading Lab are finished but hidden for this release (`Features.kt`).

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
| **Mastra** | Two agents. One writes the parent's weekly note. The other plans each child's questions: subject mix, difficulty and topics | On when `COACH_MODEL` and a provider key are set. Without them, built-in rules do both jobs, and the page says so |
| **Sentry** | Error reports with user, request and history details removed | On when `NEXT_PUBLIC_SENTRY_DSN` is set |

## How questions are chosen

Questions are picked at random from a checked list, so nothing a child sees is written live by AI. Each week a Mastra agent reads the child's class, age (optional), results by subject and topic, and how heavy their phone use is, and makes a plan. Convex then checks the plan (`web/convex/plan.ts`):

- Every subject stays in the mix, and a subject the parent picks still gets at least half of the questions.
- Difficulty stays within one class of the child's own. It only goes up in a subject that is going well.
- After heavy phone use, or if a child is young for their class, questions never get harder. Heavy use also means shorter ones.

The plan guides practice in the browser. The Android app still uses its own rules: random within the class, with more from weak subjects.

## Privacy

- No names, voices, locations or messages are stored. Nicknames stay in the browser.
- The website never uses the microphone. The voice is a set of recordings shipped with the site. If one can't load, the browser's own voice is the backup.
- The two agents see class, age if a parent adds it, and totals. Never a name, an id or a single answer.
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
- The coach writes at most one note per child per day, and the planner one plan a week, or one a day if the parent asks. Each stops at 100 a day for the whole site, then the free built-in rules take over. It costs nothing until you add a model key.

## Known limits

- There is no PIN reset and no way to move a family to another browser yet.
- English only. The voice has an American accent; the free model has no Indian English voice.
- Questions were written for this project and still need a teacher's review.
