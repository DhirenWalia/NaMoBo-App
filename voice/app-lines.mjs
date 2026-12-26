// Works out what the phone app should say for each English question.
// Usage: node app-lines.mjs --write   (updates "ttsText" in the app's question pack)
import { readFileSync, writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

export const PACK = "../android/app/src/main/assets/content/pack.json";
const FRACTIONS = { "1/2": "half", "1/4": "one quarter", "2/4": "two quarters", "3/4": "three quarters", "1/5": "one fifth", "2/5": "two fifths", "3/5": "three fifths", "4/5": "four fifths", "2/10": "two tenths", "5/10": "five tenths", "6/10": "six tenths" };

/** Small grammar slips in the printed question. */
export function fixPrompt(p) {
  return p
    .replace(/^What color is a (milk|chocolate)\?/, "What color is $1?")
    .replace(/^What color is a (sky)\?/, "What color is the $1?")
    .replace(/^((?:Draw|What color is|What sound does|What is the area of)) a (?=[AEIOU]|orange|apple)/i, "$1 an ")
    .replace(/^What is a baby (.+) called\?/, "What is a baby $1 called?");
}

/** Turns maths signs into words. */
function sum(s) {
  return s
    .replace(/\((-?\d+)\)/g, "$1")
    .replace(/(^|[\s,])-(\d)/g, "$1minus $2")
    .replace(/\s*[−-]\s+/g, " minus ")
    .replace(/\s*\+\s*/g, " plus ").replace(/\s*×\s*/g, " times ").replace(/\s*÷\s*/g, " divided by ")
    .replace(/(\d)x\b/g, "$1 x").replace(/\s*=\s*/g, " equals ").replace(/\s+/g, " ").trim();
}

export function spoken(prompt) {
  let p = prompt.replace(/\s*[\u{1F300}-\u{1FAFF}\u2600-\u27BF\u2B50\u26F5\u2614\u2615\uFE0F]+/gu, "").trim();
  let m;
  if ((m = p.match(/^Odd one out \((.+)\):$/))) return `Which is the odd one out? ${m[1]}.`;
  if ((m = p.match(/^(?:Puzzle|Missing number): (\d+) \+ \? = (\d+)$/))) return `${m[1]} plus what number makes ${m[2]}?`;
  if ((m = p.match(/^(?:Pattern|Find next): (.+), \?$/))) return `What comes next? ${m[1]}.`;
  if ((m = p.match(/^Solve: (.+)\. Find x\.$/))) return `${sum(m[1])}. What is x?`;
  if ((m = p.match(/^If (.+), what is x\?$/))) return `If ${sum(m[1])}, what is x?`;
  if ((m = p.match(/^(\d+\/\d+) of (\d+) = \?$/))) {
    if (!FRACTIONS[m[1]]) throw new Error(`Unknown fraction: ${p}`);
    return `What is ${FRACTIONS[m[1]]} of ${m[2]}?`;
  }
  if ((m = p.match(/^(?:Value of|What is) (\d+)²/))) return `What is ${m[1]} squared?`;
  if ((m = p.match(/^(?:(?:Integers|Calculate): )?([-\d(].*) = \?$/))) return `What is ${sum(m[1])}?`;
  if ((m = p.match(/^Area of rectangle (\d+) cm × (\d+) cm\?$/))) return `What is the area of a rectangle, ${m[1]} centimetres by ${m[2]} centimetres?`;
  if ((m = p.match(/^Perimeter of rectangle \((\d+) × (\d+)\)\?$/))) return `What is the perimeter of a rectangle, ${m[1]} by ${m[2]}?`;
  if ((m = p.match(/^Perimeter of a square of side (\d+) cm\?$/))) return `What is the perimeter of a square with a side of ${m[1]} centimetres?`;
  if ((m = p.match(/^Average of (.+)\?$/))) return `What is the average of ${sum(m[1])}?`;
  if ((m = p.match(/^(Comparative|Superlative) degree of '(.+)':$/))) return `What is the ${m[1].toLowerCase()} form of ${m[2]}?`;
  if ((m = p.match(/^(Plural|Antonym) of '(.+)'\?$/))) return m[1] === "Plural" ? `What is the plural of ${m[2]}?` : `What is the opposite of ${m[2]}?`;
  if ((m = p.match(/^In '(.+)', (which word .+)$/))) return `Listen: ${m[1].replace(/([^.!?])$/, "$1.")} W${m[2].slice(1)}`;
  return p
    .replace(/^Choose the correct article: ___ (.+)$/, "Choose the correct article. Blank, $1.")
    .replace(/\s*___\s*/g, ", blank, ").replace(/, blank, \.$/, ", blank.")
    .replace(/(\d+)°/g, "$1 degrees").replace("3rd", "third").replace(/(\d+)%/g, "$1 percent")
    .replace(/'([^']+)'/g, "$1").replace(/ Result\?$/, " What is the result?")
    .replace(/:$/, ".").replace(/([^.?!])$/, "$1.");
}

/** The English questions the app shows, youngest classes first. */
export const shown = (items) => items.filter((i) => i.lang === "en" && i.subject !== "HINDI" && i.kind !== "READ_ALOUD").sort((a, b) => a.class - b.class);
/** What Tara says after an answer. */
export const reactions = () => Object.values(JSON.parse(readFileSync("../android/app/src/main/assets/content/reactions.json", "utf8"))).flat();
export const appLines = () => [...new Set([...reactions(), ...shown(JSON.parse(readFileSync(PACK, "utf8")).items).map((i) => i.ttsText)])];

if (import.meta.url === pathToFileURL(process.argv[1] ?? "").href) {
  const raw = readFileSync(PACK, "utf8");
  const pack = JSON.parse(raw);
  let prompts = 0, lines = 0;
  for (const i of shown(pack.items)) {
    const p = fixPrompt(i.prompt), t = spoken(p);
    if (/[+×÷=°%²_−?].*[A-Za-z]*[+×÷=°%²_−]|[+×÷=°%²_−\/']/.test(t.replace(/'s\b|s'/g, ""))) console.log("CHECK:", i.prompt, "->", t);
    if (p !== i.prompt) prompts++;
    if (t !== i.ttsText) lines++;
    i.prompt = p; i.ttsText = t;
  }
  console.log({ prompts, lines, unique: new Set(shown(pack.items).map((i) => i.ttsText)).size });
  if (process.argv.includes("--write")) {
    pack.packVersion = Math.max(pack.packVersion, 5);
    writeFileSync(PACK, JSON.stringify(pack, null, raw.match(/^\{\r?\n( +)/)?.[1].length ?? 0));
  } else {
    const seen = new Set();
    for (const i of shown(pack.items)) { const k = i.ttsText.replace(/\d+/g, "N").split(" ").slice(0, 4).join(" "); if (!seen.has(k)) { seen.add(k); console.log(i.prompt, " => ", i.ttsText); } }
  }
}
