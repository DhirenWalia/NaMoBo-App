/**
 * Everything the website says out loud. Each line is built from the text on screen, then recorded once
 * (see /voice). A test checks that every line has a recording, so sound and screen can't drift apart.
 */
export const LINES = {
  hello: "Hi there! I'm Tara. What shall we do today?",
  blocked: "Oops! This app is resting right now. Let's pick another one!",
  almost: ["Ooh, so close! Have another go.", "Not quite. You can do it, try again!"],
  great: ["Woohoo! You got it, first try!", "Yes! That's exactly right. Amazing!", "Wow, brilliant! You're a superstar!"],
  kept: "You did it! I love how you kept trying.",
  learn: "Good try! Let's learn this one together.",
} as const;

const OPS: Record<string, string> = { "+": "plus", "-": "minus", "×": "times", "÷": "divided by" };
const clean = (s: string) => s.replace(/[‘’“”"]/g, "").replace(/\s+/g, " ").trim();

export function sayQuestion(prompt: string): string {
  const sum = prompt.match(/^(\d+) ([+\-×÷]) (\d+) = \?$/);
  if (sum) return `What is ${sum[1]} ${OPS[sum[2]]} ${sum[3]}?`;
  const next = prompt.match(/^([\d, ]+), \?$/);
  if (next) return `Here's a number pattern. ${next[1]}. What comes next?`;
  return clean(prompt.replace("...", "blank"));
}
export const sayChoices = (o: string[]) => `Is it ${o.slice(0, -1).map(clean).join(", ")}, or ${clean(o[o.length - 1])}?`;
export const sayHint = (hint: string) => clean(hint.replace("...", "blank"));
export const sayAnswer = (answer: string) => `The answer is ${clean(answer)}.`;

/** Short, stable file name for a line (cyrb53). Changing the words changes the file. */
export function clipId(text: string): string {
  let a = 0xdeadbeef, b = 0x41c6ce57;
  for (let i = 0; i < text.length; i++) {
    const c = text.charCodeAt(i);
    a = Math.imul(a ^ c, 2654435761);
    b = Math.imul(b ^ c, 1597334677);
  }
  a = Math.imul(a ^ (a >>> 16), 2246822507) ^ Math.imul(b ^ (b >>> 13), 3266489909);
  b = Math.imul(b ^ (b >>> 16), 2246822507) ^ Math.imul(a ^ (a >>> 13), 3266489909);
  return (4294967296 * (2097151 & b) + (a >>> 0)).toString(36);
}

export function allLines(bank: { prompt: string; options: string[]; answer: string; hint: string }[]): string[] {
  const fixed = Object.values(LINES).flatMap((x) => (typeof x === "string" ? [x] : [...x]));
  return [...new Set([...fixed, ...bank.flatMap((q) => [sayQuestion(q.prompt), sayChoices(q.options), sayHint(q.hint), sayAnswer(q.answer)])])];
}
