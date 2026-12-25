import { KokoroTTS } from "kokoro-js";
import { env } from "@huggingface/transformers";
import { mkdirSync } from "node:fs";
env.cacheDir = "./.cache";
mkdirSync("samples", { recursive: true });
let t = Date.now();
const tts = await KokoroTTS.from_pretrained("onnx-community/Kokoro-82M-v1.0-ONNX", { dtype: "q8", device: "cpu" });
console.log("ready", Date.now() - t, "ms");
const text = "Woohoo! You got it! Here's the next one. What is seventeen plus six? Is it 21, 23, 26, or 18?";
for (const voice of ["af_heart", "af_bella", "bf_emma"]) {
  t = Date.now();
  const a = await tts.generate(text, { voice, speed: 0.95 });
  await a.save(`samples/${voice}.wav`);
  let peak = 0; for (const x of a.audio) peak = Math.max(peak, Math.abs(x));
  console.log(voice, (a.audio.length / a.sampling_rate).toFixed(1), "s audio in", ((Date.now() - t) / 1000).toFixed(1), "s, peak", peak.toFixed(2));
}
