// Records the demo video's narrator: a soft blend of voices, so it isn't mistaken for Tara.
// Usage: node narrate.mjs            records every line
//        node narrate.mjs speak      records only the lines named
//        node narrate.mjs child      records the child's word in the speaking scene, also a computer voice
//        node narrate.mjs samples    records one line in a few blends, to compare
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { AutoTokenizer, env, StyleTextToSpeech2Model, Tensor } from "@huggingface/transformers";
import { KokoroTTS } from "kokoro-js";
import { NARRATION } from "../video/script.mjs";
env.cacheDir = "./.cache";
const OUT = "../video/raw/voice", MODEL = "onnx-community/Kokoro-82M-v1.0-ONNX", RATE = 24000;
mkdirSync(OUT, { recursive: true });
const model = await StyleTextToSpeech2Model.from_pretrained(MODEL, { dtype: "q8", device: "cpu", session_options: { intraOpNumThreads: 4 } });
const tts = new KokoroTTS(model, await AutoTokenizer.from_pretrained(MODEL));

const styles = (name) => { const b = readFileSync(`node_modules/kokoro-js/voices/${name}.bin`); return new Float32Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.length)); };
/** A voice is a table of numbers, so voices can be averaged into a new one. */
function blend(parts) {
  const all = parts.map(([n, w]) => [styles(n), w]), out = new Float32Array(all[0][0].length);
  for (const [s, w] of all) for (let i = 0; i < out.length; i++) out[i] += s[i] * w;
  return out;
}
let style;
tts.generate_from_ids = async (ids, { speed }) => {
  const at = 256 * Math.min(Math.max(ids.dims.at(-1) - 2, 0), 509);
  const { waveform } = await model({ input_ids: ids, style: new Tensor("float32", style.slice(at, at + 256), [1, 256]), speed: new Tensor("float32", [speed], [1]) });
  return { audio: waveform.data };
};
async function speak(line, speed) {
  const out = [], segs = []; let len = 0;
  for (const bit of line.split(/(\|\|?)/).map((s) => s.trim()).filter(Boolean)) {
    if (bit[0] === "|") { out.push(new Float32Array(Math.round(RATE * (bit.length > 1 ? 0.62 : 0.26)))); len += out.at(-1).length; continue; }
    const { audio } = await tts.generate(bit, { voice: "af_heart", speed });
    const loud = (v) => Math.abs(v) > 0.008, a = Math.max(0, audio.findIndex(loud) - 480), b = Math.min(audio.length, audio.findLastIndex(loud) + 2400);
    const cut = audio.slice(a, b);
    for (let i = 0; i < 480; i++) { cut[i] *= i / 480; cut[cut.length - 1 - i] *= i / 480; }
    out.push(cut); segs.push({ text: bit, from: len / RATE, to: (len + cut.length) / RATE }); len += cut.length;
  }
  const x = new Float32Array(out.reduce((n, p) => n + p.length, 0)); let at = 0;
  for (const p of out) { x.set(p, at); at += p.length; }
  const peak = x.reduce((m, v) => Math.max(m, Math.abs(v)), 0);
  return { x: x.map((v) => (v / peak) * 0.85), segs };
}
function wav(file, x) {
  const b = Buffer.alloc(44 + x.length * 2);
  b.write("RIFF", 0); b.writeUInt32LE(36 + x.length * 2, 4); b.write("WAVEfmt ", 8); b.writeUInt32LE(16, 16); b.writeUInt16LE(1, 20); b.writeUInt16LE(1, 22);
  b.writeUInt32LE(RATE, 24); b.writeUInt32LE(RATE * 2, 28); b.writeUInt16LE(2, 32); b.writeUInt16LE(16, 34); b.write("data", 36); b.writeUInt32LE(x.length * 2, 40);
  x.forEach((v, i) => b.writeInt16LE(Math.round(v * 32767), 44 + i * 2));
  writeFileSync(file, b);
}
const BLENDS = { A: [["af_bella", 0.45], ["af_nicole", 0.55]], B: [["af_heart", 0.5], ["af_nicole", 0.5]], C: [["af_bella", 0.6], ["bf_isabella", 0.4]], D: [["af_nicole", 1]] };
if (process.argv[2] === "samples") {
  for (const [k, b] of Object.entries(BLENDS)) { style = blend(b); const { x } = await speak(NARRATION.tears + " | " + NARRATION.end, 0.9); wav(`${OUT}/sample-${k}.wav`, x); console.log(k, (x.length / RATE).toFixed(1)); }
} else if (process.argv[2] === "child") {
  // Spoken slowly, then played faster, which lifts the pitch to something like a child's.
  style = blend([["af_sky", 1]]); const { x } = await speak("Foxes!", 0.75), up = 1.3;
  wav(`${OUT}/child.wav`, Float32Array.from({ length: Math.floor(x.length / up) - 1 }, (_, i) => { const p = i * up, k = Math.floor(p); return x[k] + (x[k + 1] - x[k]) * (p - k); }));
  console.log("child", (x.length / up / RATE).toFixed(2));
} else {
  style = blend(BLENDS[process.env.BLEND ?? "A"]);
  const only = process.argv.slice(2), timing = only.length ? JSON.parse(readFileSync(`${OUT}/timing.json`, "utf8")) : {};
  for (const [name, line] of Object.entries(NARRATION)) { if (only.length && !only.includes(name)) continue; const { x, segs } = await speak(line, 0.9); wav(`${OUT}/${name}.wav`, x); timing[name] = { len: x.length / RATE, segs }; console.log(name, (x.length / RATE).toFixed(1)); }
  writeFileSync(`${OUT}/timing.json`, JSON.stringify(timing));
}
