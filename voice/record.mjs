// Records every line the website or the phone app speaks. Safe to stop and restart: finished lines are skipped.
// Usage, from this folder: node record.mjs web|app [part] [parts]
import { copyFileSync, existsSync, mkdirSync, readdirSync, renameSync, unlinkSync, writeFileSync } from "node:fs";
import { Mp3Encoder } from "@breezystack/lamejs";
import { AutoTokenizer, env, StyleTextToSpeech2Model } from "@huggingface/transformers";
import { KokoroTTS } from "kokoro-js";
import { registerHooks } from "node:module";
import { appLines } from "./app-lines.mjs";

// The website's files import each other without ".ts", which Node needs spelled out.
registerHooks({ resolve: (name, ctx, next) => next(/^\.\.?\/[^.]+$/.test(name) && ctx.parentURL?.includes("/web/convex/") ? `${name}.ts` : name, ctx) });
const { BANK } = await import("../web/convex/questions.ts"), { allLines, clipId } = await import("../web/convex/say.ts");

const VOICE = "af_heart";
const WEB = "../web/public/voice";
const app = process.argv[2] === "app";
if (!app && process.argv[2] !== "web") throw new Error("Say which to record: web or app");
const OUT = app ? "../android/app/src/main/assets/voice" : WEB;
const KBPS = app ? 40 : 48; // smaller files keep the app download small. At 32 the encoder writes silence!
const [part, parts] = [Number(process.argv[3] ?? 0), Number(process.argv[4] ?? 1)];
env.cacheDir = "./.cache";
mkdirSync(OUT, { recursive: true });
const lines = app ? appLines() : allLines(BANK);
const wanted = new Set(lines.map((l) => `${clipId(l)}.mp3`));
// Clear out clips whose wording has changed.
if (part === 0) for (const f of readdirSync(OUT)) if (f.endsWith(".mp3") && !wanted.has(f)) unlinkSync(`${OUT}/${f}`);
// The website may already have the same line.
if (app && part === 0) for (const f of wanted) if (existsSync(`${WEB}/${f}`) && !existsSync(`${OUT}/${f}`)) copyFileSync(`${WEB}/${f}`, `${OUT}/${f}`);
const todo = lines.filter((l, i) => i % parts === part && !existsSync(`${OUT}/${clipId(l)}.mp3`));
console.log(`part ${part}: ${todo.length} lines to record`);
const MODEL = "onnx-community/Kokoro-82M-v1.0-ONNX";
// A few threads is faster than all of them, and leaves the computer usable.
const model = await StyleTextToSpeech2Model.from_pretrained(MODEL, { dtype: "q8", device: "cpu", session_options: { intraOpNumThreads: parts > 1 ? 2 : 4, interOpNumThreads: 1 } });
const tts = new KokoroTTS(model, await AutoTokenizer.from_pretrained(MODEL));

/** Trims silence, evens out loudness and adds a short natural pause at the end. */
function polish(x, rate) {
  const loud = (v) => Math.abs(v) > 0.01;
  const a = Math.max(0, x.findIndex(loud) - rate * 0.03), b = Math.min(x.length, x.findLastIndex(loud) + rate * 0.08);
  const y = x.slice(a, b);
  let peak = 0;
  for (const v of y) peak = Math.max(peak, Math.abs(v));
  const out = new Int16Array(y.length + Math.round(rate * 0.18));
  for (let i = 0; i < y.length; i++) out[i] = Math.round((y[i] / peak) * 0.89 * 32767);
  return { pcm: out, peak };
}
let done = 0;
for (const line of todo) {
  const { audio, sampling_rate: rate } = await tts.generate(line, { voice: VOICE, speed: 0.92 });
  const { pcm, peak } = polish(audio, rate);
  const seconds = pcm.length / rate;
  if (!(peak >= 0.05) || seconds < 0.4 || seconds > 4 + line.length * 0.16) throw new Error(`Bad recording (${seconds.toFixed(1)} s, peak ${peak}): ${line}`);
  const enc = new Mp3Encoder(1, rate, KBPS);
  const chunks = [];
  for (let i = 0; i < pcm.length; i += 1152) chunks.push(Buffer.from(enc.encodeBuffer(pcm.subarray(i, i + 1152))));
  chunks.push(Buffer.from(enc.flush()));
  const file = `${OUT}/${clipId(line)}.mp3`, mp3 = Buffer.concat(chunks);
  if (mp3.filter((b) => b === 0).length > mp3.length / 2) throw new Error(`The file came out silent: ${line}`);
  writeFileSync(`${file}.tmp`, mp3);
  renameSync(`${file}.tmp`, file);
  if (++done % 25 === 0) console.log(`part ${part}: ${done}/${todo.length}`);
}
console.log(`part ${part}: finished`);
