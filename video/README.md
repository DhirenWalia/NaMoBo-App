# The demo video, as code

`scenes.js` draws every frame, `make.mjs` times it, mixes the sound and writes the MP4, and `script.mjs` holds the narrator's words. Nothing was edited by hand.

| In the video | What it is |
| --- | --- |
| The cartoon, question, stars and closed app | A real recording of the live website, 25 December 2026 (`film-site.mjs`) |
| The phone with YouTube | A real screen recording of the app on a Galaxy A34. The time before the break was set to one minute for filming |
| Tara's spoken lines | On the website, the same recordings it plays. On the real phone, the question was added afterwards in the same voice, because app 1.0.1 made no sound |
| The child saying "Foxes!" | A drawn example. The question and Tara's lines are the app's own. The child's word is a computer voice |
| The child, the bedroom, Tara beside the phones | Drawn |
| The parent card | Drawn, with the numbers from the demo family's sample week |
| The question plan | Drawn. The numbers, topics and reason come from a real plan made by the live site for a demo child |
| The narrator | A computer voice: a blend of two Kokoro voices (`../voice/narrate.mjs`) |
| Music and sounds | Made by code in `make.mjs` |

The cartoon on the phone is [Big Buck Bunny](https://peach.blender.org), © Blender Foundation, CC BY 3.0.

To make it again you need Windows with Chrome, Node 22, and recordings in `raw/`, which are not kept in the repo. The moving picture also needs Python with Pillow:

```bash
node film-site.mjs                    # films the website
node phone-frames.mjs                 # turns the phone recording into pictures
(cd ../voice && node narrate.mjs && node narrate.mjs child)  # records the narrator and the child's word
node make.mjs sheet 5 40 80           # a quick look at a few moments
node make.mjs                         # the whole video, into out/
node gif.mjs                          # the moving picture in the main README
```
