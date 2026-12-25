// Records the demo video's narrator, in a different voice from Tara's.
import { mkdirSync } from "node:fs";
import { AutoTokenizer, env, StyleTextToSpeech2Model } from "@huggingface/transformers";
import { KokoroTTS } from "kokoro-js";
import { NARRATION } from "../video/script.mjs";
env.cacheDir = "./.cache"; env.allowRemoteModels = true;
mkdirSync("../video/raw/voice", { recursive: true });
const MODEL = "onnx-community/Kokoro-82M-v1.0-ONNX";
const model = await StyleTextToSpeech2Model.from_pretrained(MODEL, { dtype: "q8", device: "cpu", session_options: { intraOpNumThreads: 4 } });
const tts = new KokoroTTS(model, await AutoTokenizer.from_pretrained(MODEL));
for (const [name, line] of Object.entries(NARRATION)) {
  const a = await tts.generate(line, { voice: "bf_emma", speed: 1 });
  await a.save(`../video/raw/voice/${name}.wav`);
  console.log(name, (a.audio.length / a.sampling_rate).toFixed(1), "s");
}
