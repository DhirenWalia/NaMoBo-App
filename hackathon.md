# Hackathon log

- **Project:** NaMoBo
- **Event:** Build Break
- **What it does:** Turns a child's screen time into short learning breaks, read aloud in a natural voice, with a weekly page for parents.
- **Live app:** https://na-mo-bo-app.vercel.app
- **Repo:** https://github.com/DhirenWalia/NaMoBo-App
- **Frontend:** Vercel
- **Convex deployment:** https://intent-mallard-112.convex.cloud
- **Components:** none
- **Partner stack:** convex, mastra, sentry
- **Convex features:** schema, indexes, queries, mutations, internal mutations, HTTP actions, crons, realtime queries
- **Auth:** none
- **AI models:** openai/gpt-oss-120b on Groq, through Mastra
- **Started:** 2026-12-20T13:21:02Z
- **Last updated:** 2026-12-26T09:32:26Z

## Partner evidence

- **Convex:** all data, answer checking, PIN lockout, phone linking API and clean-up (`web/convex/schema.ts`, `web/convex/play.ts`, `web/convex/http.ts`, `web/convex/crons.ts`)
- **Mastra:** two agents with tools, one writing the parent's weekly note and one planning each child's questions, both with a rules fallback (`web/lib/coach.ts`, `web/lib/planner.ts`, `web/convex/plan.ts`, `web/tests/agent.test.ts`)
- **Sentry:** scrubbed error capture in browser and server; off until a DSN is set (`web/lib/sentry.ts`, `web/instrumentation.ts`, `web/instrumentation-client.ts`)

## Log

### 2026-12-25 - e4e75cf
Built the web app from scratch in a new repo: a pretend-phone trial, a child screen that reads questions aloud, and a PIN-protected parent page. The visual style follows the team's earlier NaMoBo Android prototype, started 2026-12-20 in a separate repo. The web app shares no code with it. Convex checks every answer on the server and never sends the answer to the child's screen early (`web/convex/play.ts`, `web/components/Break.tsx`).
Later the same day: moved to English only, replaced the browser voice with recorded lines made once with the open Kokoro model, and reshaped the home page into an introduction, demo, app download and parent sign-in. AI notes are capped per child and per day (`web/convex/say.ts`, `web/lib/useVoice.ts`, `voice/record.mjs`, `web/convex/coach.ts`).
Then redesigned the site: a playable question on the home page, an animated guide, and stars that grow into a kolam (`web/components/HeroPhone.tsx`, `web/components/Kolam.tsx`). Copied the team's Android prototype into `android/` (source: github.com/DhirenWalia/NaMoBo, commit 543b0f2, first commit 2026-12-20). Then linked it to Convex: a parent types a code, and the phone sends daily totals and picks up the break gap (`android/app/src/main/java/com/example/data/sync/WebLink.kt`, `web/convex/devices.ts`). Corrected the app's privacy text to match.
Then made the app English only, removed the microphone permission, and gave it the same recorded voice as the website. This also fixed 43 questions where the app read out different numbers from the ones on screen (`android/app/src/main/java/com/example/Features.kt`, `android/app/src/main/java/com/example/speech/VoiceClips.kt`, `voice/app-lines.mjs`).
Tested the app on a Galaxy A34 (Android 16) against the local Convex backend: linking, breaks over YouTube, blocking and live totals on the parent page all worked. Fixed what the test turned up, including breaks lost after Android closed the app (`android/app/src/main/java/com/example/ui/NamoboViewModel.kt`, `android/app/src/main/java/com/example/kidmode/KidModeService.kt`).
Put the Convex backend live. Kid Mode can now only be ended by a parent, with a button behind the PIN; pressing Back no longer ends it (`android/app/src/main/java/com/example/ui/parent/ParentScreens.kt`).
Put the website live on Vercel, connected to the live Convex backend, and made the Mastra coach work with Groq models (`web/lib/coach.ts`).
Turned on Sentry on the live site. The weekly note now says why the AI coach didn't answer and can be retried after a minute (`web/lib/coach.ts`, `web/convex/coach.ts`).
Got the Mastra coach writing weekly notes on the live site with Groq (`web/lib/coach.ts`), and linked a real phone to the live parent page.
Published the Android app (tag `app-v1.0.0`) and turned on the download button.
Added a Mastra planner that sets each child's subject mix, difficulty and topics from class, age, results and phone use. Convex checks every plan against fixed limits (`web/lib/planner.ts`, `web/convex/plan.ts`, `web/convex/plans.ts`). Fixed videos carrying on in a floating window over the question; they now pause and resume (`android/app/src/main/java/com/example/kidmode/KidModeService.kt`). Made the demo video with scripts in `video/`. Published it as app version 1.0.1 (tag `app-v1.0.1`).

### 2026-12-26 - c83df61
Fixed the app's silent voice: 1,964 of its recordings had been saved without sound, so all of them were recorded again and a test now catches silent files (`voice/record.mjs`, `web/tests/questions.test.ts`). Made the planner faster (`web/lib/planner.ts`). Published it as app version 1.0.2 (tag `app-v1.0.2`).

### 2026-12-26 - 9bb78a7
Added spoken answers to the Android app: a child can say the answer instead of tapping. A parent has to turn it on in Settings, and it is off by default. It uses only Android's on-device speech recogniser, with no online fallback, and stops listening when the app is left (`android/app/src/main/java/com/example/speech/SpeechInput.kt`). When it is unsure, it asks again rather than guessing (`android/app/src/main/java/com/example/engine/speech/SpokenAnswer.kt`, `android/app/src/test/java/com/example/SpokenAnswerTest.kt`). Tried on a Galaxy A34, where it understood the spoken answers. That test also showed Kid Mode hiding Android's microphone question; it now shows when a parent asks (`android/app/src/main/java/com/example/kidmode/KidModeService.kt`).
Tara now reacts out loud to each answer, right or wrong, in her recorded voice (`android/app/src/main/java/com/example/speech/Reactions.kt`, `voice/record.mjs`). Published it as app version 1.1.0 (tag `app-v1.1.0`).

### 2026-12-26 - 17767f8
Added a scene to the demo video where a child says the answer and Tara cheers. It is drawn and labelled "A drawn example"; the question and Tara's lines are the app's own recordings, and the child's word is a computer voice (`video/scenes.js`, `video/make.mjs`, `video/script.mjs`, `voice/narrate.mjs`). The video now runs about two minutes, and `video/README.md` says what is real and what is drawn. Earlier the same day, the project's own code was put under the PolyForm Strict licence (`LICENSE.md`).
Published the demo video on YouTube (https://youtu.be/mvHEty4jQZk) and linked it from the home page. The home page shows a picture and loads nothing from YouTube until someone clicks (`web/app/page.tsx`, `web/lib/links.ts`). Added real screens of the app and website to the README.
Fixed the question planner sometimes making a child's best subject easier. Convex now drops that change, unless the child needs gentler questions all round (`web/convex/plan.ts`, `web/tests/plan.test.ts`).
