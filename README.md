# NaMoBo

**Don't ban the phone. Break up the scrolling.**

[![Part of the demo video. A child scrolls through endless videos at night. A star called Tara appears, a cartoon pauses, and Tara asks one short question. The right answer sets off confetti, and the cartoon carries on.](docs/images/demo.gif)](https://youtu.be/mvHEty4jQZk)

**[▶ Watch the two-minute demo video](https://youtu.be/mvHEty4jQZk)**

Taking the phone away usually ends in tears. NaMoBo tries something gentler. It pauses a child's videos for one short question, reads it aloud in a warm voice, and sends them straight back with a few stars. Parents get a simple weekly page that shows what is going well and what needs a little help. It is made for children in Classes 1 to 5.

**[Try it live](https://na-mo-bo-app.vercel.app)** · [One-minute trial, no sign-up](https://na-mo-bo-app.vercel.app/try) · [Download the Android app](https://github.com/DhirenWalia/NaMoBo-App/raw/app-v1.1.0/NaMoBo.apk) (1.1.0, 45 MB, Android 8 or newer) · [Build log](hackathon.md)

Built in week 2 of [Build Break](https://buildbreak.sh), with [Convex](https://convex.dev), [Mastra](https://mastra.ai) and [Sentry](https://sentry.io).

## The short version

- **It works over real apps.** The Android app counts time in the apps a parent allows, then pauses the video for one question. Apps the parent hasn't added stay closed.
- **Nobody has to read.** Every question is spoken by Tara, a friendly star, using recordings made in advance.
- **Wrong answers are safe.** The first miss gets "try again", the second a hint, and the third the answer. There are stars for trying.
- **AI plans, but never improvises.** An agent decides what a child should practise. The questions come from a fixed list, so nothing a child sees or hears is written live by AI.
- **Code checks the AI.** Every plan passes through fixed limits before it is used. [What those limits are](#why-the-ai-can-be-trusted).
- **Very little is stored.** No names, voices, locations or messages. Children can answer out loud if a parent turns it on (off by default). Android turns the speech into words on the phone, and the sound is never saved or sent.

## What each partner does

| Partner | What it does in NaMoBo | Where to look |
| --- | --- | --- |
| [Convex](https://convex.dev) | The database, all the rules and the live updates. It picks questions, checks answers on the server, keeps stars, locks the parent PIN after wrong tries, links phones with a one-time code, takes in their daily totals and clears out old demo families. | [play.ts](web/convex/play.ts), [plans.ts](web/convex/plans.ts), [http.ts](web/convex/http.ts), [schema.ts](web/convex/schema.ts), [crons.ts](web/convex/crons.ts) |
| [Mastra](https://mastra.ai) | Two agents, each with its own tool. The **planner** sets a child's mix of subjects, difficulty and topics for the week. The **coach** writes the parent a short weekly note. | [planner.ts](web/lib/planner.ts), [coach.ts](web/lib/coach.ts), [agent.test.ts](web/tests/agent.test.ts) |
| [Sentry](https://sentry.io) | Reports errors from the browser and the server. User, request, history and extra details are removed before anything is sent, because the error may come from a child's screen. | [sentry.ts](web/lib/sentry.ts), [instrumentation.ts](web/instrumentation.ts) |

Both agents use the open model gpt-oss-120b, run by [Groq](https://groq.com). The website is Next.js on Vercel, and the app is native Kotlin.

**Jump to:** [What happens](#what-happens) · [A look inside](#a-look-inside) · [Why the AI can be trusted](#why-the-ai-can-be-trusted) · [Privacy](#privacy) · [What was tested](#what-was-tested) · [How it is built](#how-it-is-built) · [What it can't do yet](#what-it-cant-do-yet) · [Run it yourself](#run-it-yourself)

## What happens

**For the child**

1. They open a cartoon, as usual.
2. After the time a parent chose, the video pauses and Tara asks one question.
3. They tap an answer. Tara cheers, or helps.
4. They earn stars, and the video carries on where it stopped. Every ten stars add a petal to their own kolam.

**For the parent**

1. Install the app on the child's phone, pick the allowed apps and set a PIN.
2. Create a family on the website and link the phone with an eight-letter code.
3. Open the parent page to see the week: questions answered, subjects going well, app time and tries at closed apps.
4. Ask for a weekly note or a fresh question plan.

## A look inside

### A break on a real phone

| 1. A video plays | 2. It pauses | 3. Tara asks | 4. Stars, then the video |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/app-watch.jpg" width="200" alt="YouTube on a phone, playing the cartoon Big Buck Bunny."> | <img src="docs/images/app-pause.jpg" width="200" alt="A pale screen with a star. It says: Time for a quick question! Below is a green button, Answer now."> | <img src="docs/images/app-question.jpg" width="200" alt="The question reads: Find next, 12, 16, 20, 24. There is a Listen button and four answers: 31, 28, 38 and 23."> | <img src="docs/images/app-stars.jpg" width="200" alt="Tara smiles on a round red pattern. It says: Awesome job! Right on the first try! Plus 5 stars. Below is a button, Back to app."> |

### More from the Android app

| Help after a miss | Drawing breaks | Other apps stay shut | The parent's side |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/app-learn.jpg" width="200" alt="Good try! Let's learn it. The correct answer is 12, with a way to remember it: add ones first, then tens. Plus 1 star."> | <img src="docs/images/app-draw.jpg" width="200" alt="Draw a candle, by tracing a faint outline. Four of five stars so far, with five colours to pick from."> | <img src="docs/images/app-closed.jpg" width="200" alt="A shield, and the words: This app isn't added to Kid Mode. Below is a button, Go to apps."> | <img src="docs/images/app-hub.jpg" width="200" alt="The Parent Hub, with an End Kid Mode button, and today's app time, learning time and stars for a child called Asha."> |

These are real screens from a Galaxy A34, taken on 25 December 2026 while testing the app before version 1.0.1. The phone's status bar is cropped off, the time between breaks was set to one minute, and Asha is a made-up child. The cartoon is [Big Buck Bunny](https://peach.blender.org), © Blender Foundation, CC BY 3.0.

### The website

<p>
  <img src="docs/images/home.jpg" width="49%" alt="The home page. The headline says: Don't ban the phone. Break up the scrolling. Beside it, a phone shows Tara asking which word rhymes with cat.">
  <img src="docs/images/try.jpg" width="49%" alt="The trial page. The headline says: Hold the phone like a child would. Beside it, a pretend phone asks 5 times 7, with four coloured answers.">
</p>

Left: the home page, with a question you can answer. Right: [the trial](https://na-mo-bo-app.vercel.app/try), where a cartoon pauses for a question on a pretend phone.

<p>
  <img src="docs/images/parent.jpg" width="49%" alt="The parent page. The headline says EVS is going best and Maths needs a little help. Below are totals for the week, questions each day and results by subject.">
  <img src="docs/images/note.jpg" width="49%" alt="A weekly note. It says the child answered 22 questions on the first try, and suggests ten minutes of maths together at the weekend. It is marked: Written by the Mastra coach from weekly totals only.">
</p>

Left: the parent page, with the demo family's sample week. Right: a weekly note the Mastra coach wrote for another demo family on the live site.

## Why the AI can be trusted

An AI can make things up, and these are children. So the AI only makes suggestions, and ordinary code has the last word ([plan.ts](web/convex/plan.ts)).

The planner sees a child's class, their age if a parent adds it, results by subject and topic, and whether phone use is light, medium or heavy. Then the code applies these rules:

- **Every subject stays in,** whatever the AI says. A subject the parent picks still gets at least half of the questions.
- **Difficulty stays within one class** of the child's own. A subject that is going well can get harder but not easier. Any other subject can get easier but not harder.
- **Heavy phone use means gentler breaks:** shorter questions, and never harder ones. Then any subject may get easier. The same goes for difficulty if a child is young for their class.
- **Only topics with real questions count.** Anything else the AI names is dropped.
- **The reason shown to parents is checked too.** If it contains a number, a medical word or a label like "addiction", a plain sentence written by code replaces it.

If the AI is slow, busy or switched off, built-in rules write the plan or the note, and the page says so.

Here is a real plan the live site made for a demo child in Class 2: 42% Maths, 32% English, 26% EVS, with easier Maths. The topics were adding, taking away and number patterns. Its reason:

> Your child is doing well in English and EVS, but maths needs a little extra practice, so we are giving more maths questions at an easier level to build confidence.

## Privacy

| | |
| --- | --- |
| **Stored online** | Class, age if a parent adds it, answers given on the website, stars, daily totals from the phone, and settings |
| **Stays on the device** | Nicknames, and which apps a child uses |
| **Never collected** | Real names, voices, locations, messages, contacts |
| **Seen by the AI** | Class, age and totals. Never a nickname, an id or a single answer |

- A family is opened by a random key kept in the browser. Only a scrambled copy (a hash) is stored, and the same is true of the PIN.
- The parent page has a button that deletes everything for good. Demo families delete themselves after two days.
- The app has a build check that fails if a forbidden permission, such as location or contacts, ever slips in.

## What was tested

| Check | Result |
| --- | --- |
| Website tests: answers, PIN lock, phone linking, plan limits, silent recordings, both agents against a stand-in as strict as Groq | 34 of 34 pass |
| Android tests | 57 written, 56 pass, 1 always skipped |
| A real phone (Galaxy A34, Android 16): breaks over YouTube, pausing and carrying on, closed apps, linking, live totals | Works |
| Live planner with the real model, 26 December 2026 | 4 of 4 plans written by AI: the first in 5 s, then 26 to 32 s when asked back to back |

These need reading with care. One phone is not every phone, four plans are not many, and no child outside the project has used it yet. Whether it really helps a child learn is still unknown.

## How it looks, and why

NaMoBo should feel like a festival, not a punishment. The colours are warm, the buttons are big, and the shapes come from Indian floor art. Stars grow into a **kolam**, so progress is something pretty rather than a score. Tara never looks cross: a wrong answer gets a thinking face, not a red one.

The typefaces are [Baloo 2](https://github.com/EkType/Baloo2) and [Mukta](https://github.com/EkType/Mukta), both under the SIL Open Font License. If a device asks for less motion, the website's animations are switched off.

## How it is built

![The child's phone sends daily totals to Convex. The browser loads pages from the website, which runs two Mastra agents. The agents use a model on Groq. Convex holds answers, stars, plans, the PIN lock and phone links, and checks limits before any AI is used. The website sends cleaned errors to Sentry.](docs/how-it-fits.svg)

### When a break appears on the phone

1. A service counts seconds in allowed apps ([KidModeService.kt](android/app/src/main/java/com/example/kidmode/KidModeService.kt)).
2. When time is up it pauses the video first. Otherwise YouTube would shrink into a small window and play over the question.
3. The app picks a question at random for the child's class, leaning towards weak subjects.
4. After the answer, the child goes back to the same app and the video carries on.
5. Now and then the phone sends that day's totals ([WebLink.kt](android/app/src/main/java/com/example/data/sync/WebLink.kt)). Whole days are sent again each time, so nothing is counted twice.

### When a child answers on the website

1. `play.start` picks a question and sends it **without the answer** ([play.ts](web/convex/play.ts)).
2. `play.answer` checks the choice on the server, gives the stars and saves the result in one step.
3. Every open page updates by itself, including the parent's.

### When the planner runs

1. The first time a child practises in a week, or when a parent asks, the site calls [`/api/plan`](web/app/api/plan/route.ts).
2. Convex checks the family and the daily limits **before** any AI is used.
3. The agent reads the child's totals through a tool and suggests a plan.
4. Convex applies the rules above and saves it. The next questions follow it.

### Where things are

| Folder | What's in it |
| --- | --- |
| [web/app](web/app), [web/components](web/components) | The pages and their parts |
| [web/convex](web/convex) | The backend: tables, rules, questions, phone linking |
| [web/lib](web/lib) | The two Mastra agents, voice playback, error cleaning |
| [web/tests](web/tests) | 34 tests |
| [android](android) | The Android app |
| [voice](voice) | Records Tara and the video's narrator |
| [video](video) | The demo video, as code |

| Page | What it does |
| --- | --- |
| `/` | What NaMoBo is, and the app download |
| `/try` | A pretend phone with a real break inside it |
| `/play` | The child's practice page |
| `/parent` | Behind a PIN: the week, note, plan, settings, phone linking, delete everything |
| `/setup` | Create a family with up to three children |

## The demo video

[![A frame from the demo video with a play button. Tara the star cheers: You did it!](web/public/video.jpg)](https://youtu.be/mvHEty4jQZk)

[Watch it on YouTube](https://youtu.be/mvHEty4jQZk). It is two minutes long and made by code, not by a video editor. The moving picture at the top comes from it. A script draws each frame, adds the narrator and plays original music written as code. The website and phone screens are real recordings. The child, the scene where a child says the answer, the parent card and the plan card are drawn. [video/README.md](video/README.md) says exactly which is which, and how to make it again.

## The voice

Every line was recorded once, on a laptop, with the open [Kokoro](https://huggingface.co/hexgrad/Kokoro-82M) voice model (Apache 2.0). Playing the recordings costs nothing and needs no key. After changing a question, record the new lines. Finished ones are skipped, and tests fail if a website line is missing or any recording is silent:

```bash
cd voice
npm install
node record.mjs web            # Node 22.18 or newer; downloads the 92 MB model the first time
node app-lines.mjs --write     # after changing the app's questions
node record.mjs app
```

## The closest thing that already exists

Learning for screen time is not a new idea. The closest app found is [Unlokid](https://play.google.com/store/apps/details?id=app.unlokid), going by its Google Play page, read on 25 December 2026. The app itself was not tried.

- **Unlokid locks first.** A child passes a quiz to open an app and earn time. NaMoBo lets them start, then breaks up the watching with one question.
- **Unlokid does things NaMoBo doesn't yet:** several languages, and time earned as a reward.
- **NaMoBo stores less.** Unlokid's page says it collects a first name, age, grade and language. NaMoBo keeps nicknames on the device.

Other apps in this area, such as KidPause and Quiz Break Kids, were found but not compared.

## What it can't do yet

- **The question plan only guides practice on the website.** The Android app still uses its own rules.
- **The questions need a teacher's review.** They were written for this project.
- **Spoken answers are new.** They need Android 12 or later with on-device speech, and have only been tried on one phone so far. Tapping always works.
- **English only.** Hindi is built but hidden for this release. The voice has an American accent, as the free model has no Indian English one.
- **Android only,** and tested on one phone. It isn't on Google Play, so Android asks for permission to install it.
- **There is no PIN reset** and no way to move a family to another browser.
- **The free AI can be slow** when several people use it at once. Then the built-in rules step in.

## What it costs to run

The voice, the demo and answer checking use no paid service. The coach writes at most one note per child per day. The planner makes one plan a week, or one a day if a parent asks. Each stops at 100 a day for the whole site, and the free rules take over.

## Run it yourself

You need Node 22.13 or newer. No accounts are needed to try it.

```bash
git clone https://github.com/DhirenWalia/NaMoBo-App.git
cd NaMoBo-App/web
npm install
CONVEX_AGENT_MODE=anonymous npx convex dev   # a backend on your computer; keep it running
npm run dev                                  # in a second terminal, then open http://localhost:3000
```

| Setting | What it switches on |
| --- | --- |
| `COACH_MODEL` and `GROQ_API_KEY` | Both agents, for example with `groq/openai/gpt-oss-120b`. Check that your AI provider allows apps used by children |
| `NEXT_PUBLIC_SENTRY_DSN` | Error reports |
| `NEXT_PUBLIC_APK_URL`, `NEXT_PUBLIC_VIDEO_URL` | Other links for the download and the video on the home page |

They are explained in [web/.env.example](web/.env.example). Without them the site still works, using the built-in rules.

Checks, from `web`:

```bash
npm test
npm run typecheck
```

The Android app needs Java 17 and the Android SDK (platform 37.0):

```bash
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest -PconvexSiteUrl=https://YOUR-DEPLOYMENT.convex.site
```

## Status

As of 26 December 2026, the website, backend, both agents, error reports and Android app 1.1.0 are live. The website was built from scratch for Build Break. The Android app grew out of the team's own prototype, started on 20 December 2026. [hackathon.md](hackathon.md) has the full log.

Next: make the phone follow the question plan, ask a teacher to review the questions, and try it with real families.

## Licence

You may read and run NaMoBo for non-commercial purposes, such as judging, study or trying it at home. You may not change it, share copies of it or sell it. The full terms are the [PolyForm Strict License 1.0.0](LICENSE.md).

This covers our own work. The fonts, the voice model and the open-source packages have their own licences.
