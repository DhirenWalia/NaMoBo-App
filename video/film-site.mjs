// Films the live website: home page, the demo break (one wrong answer, then the right one), a blocked app, the download.
import { mkdirSync, rmSync, writeFileSync } from "node:fs";
import { BANK } from "../web/convex/questions.ts";
import { openChrome, sleep } from "./cdp.mjs";

const SITE = process.argv[2] ?? "https://na-mo-bo-app.vercel.app";
const OUT = "raw/site";
rmSync(OUT, { recursive: true, force: true }); mkdirSync(OUT, { recursive: true });
const c = await openChrome();
await c.send("Page.enable"); await c.send("Runtime.enable");
await c.send("Emulation.setDeviceMetricsOverride", { width: 1920, height: 1080, deviceScaleFactor: 1, mobile: false });
await c.send("Emulation.setScrollbarsHidden", { hidden: true });
await c.send("Page.addScriptToEvaluateOnNewDocument", { source: `(() => {
  window.__audio = []; const P = HTMLMediaElement.prototype, play = P.play;
  P.play = function () { const e = { src: this.src, t: Date.now(), end: null }; __audio.push(e); const stop = () => { e.end ??= Date.now(); }; this.addEventListener("pause", stop, { once: true }); this.addEventListener("ended", stop, { once: true }); return play.call(this); };
  const add = () => { if (window.__cur) return; const d = document.createElement("div"); d.style.cssText = "position:fixed;left:1330px;top:760px;width:26px;height:26px;margin:-13px;border-radius:50%;background:#2b1b1199;border:3px solid #fff;box-shadow:0 1px 6px #0006;z-index:99999;pointer-events:none;transition:left .55s ease,top .55s ease,transform .12s"; document.documentElement.style.zoom = 4 / 3; document.documentElement.append(d); window.__cur = d; };
  document.addEventListener("DOMContentLoaded", () => setTimeout(add, 50));
})()` });
const frames = [], marks = [], audio = []; let n = 0;
c.on("Page.screencastFrame", (p) => { const f = `${String(n++).padStart(5, "0")}.jpg`; writeFileSync(`${OUT}/${f}`, Buffer.from(p.data, "base64")); frames.push({ f, t: p.metadata.timestamp * 1000 }); void c.send("Page.screencastFrameAck", { sessionId: p.sessionId }); });
const mark = (name) => { marks.push({ name, t: Date.now() }); console.log(name); };
const keepAudio = async () => audio.push(...(await c.run("(() => { const a = window.__audio ?? []; window.__audio = []; return a; })()")));
const click = async (js) => {
  await c.run(`(async () => { const e = ${js}; if (!e) throw new Error("Not found: " + ${JSON.stringify(js)}); const b = e.getBoundingClientRect(); __cur.style.left = (b.x + b.width / 2) * .75 + "px"; __cur.style.top = (b.y + b.height / 2) * .75 + "px"; await new Promise(r => setTimeout(r, 650)); __cur.style.transform = "scale(.7)"; await new Promise(r => setTimeout(r, 130)); __cur.style.transform = ""; e.click(); })()`);
};
const button = (t) => `[...document.querySelectorAll("button")].find(b => !b.disabled && b.textContent.includes(${JSON.stringify(t)}))`;
const until = async (js, ms = 25000) => { const end = Date.now() + ms; while (Date.now() < end) { if (await c.run(js)) return; await sleep(120); } throw new Error("Waited too long: " + js); };
const scroll = (js, ms) => c.run(`(async () => { const a = scrollY, b = a + ${js}, t0 = performance.now(); await new Promise(done => { const s = (t) => { const k = Math.min(1, (t - t0) / ${ms}), q = k < .5 ? 2 * k * k : 1 - (2 - 2 * k) ** 2 / 2; scrollTo({ top: a + (b - a) * q, behavior: "instant" }); k < 1 ? requestAnimationFrame(s) : done(); }; requestAnimationFrame(s); }); })()`);

try {
  await c.send("Page.navigate", { url: SITE }); await sleep(3500);
  await c.send("Page.startScreencast", { format: "jpeg", quality: 88, maxWidth: 1920, maxHeight: 1080, everyNthFrame: 1 });
  mark("home"); await sleep(6500);
  await c.run("window.__audio = []");
  await click(`[...document.querySelectorAll("a")].find(a => a.textContent.trim() === "Try the demo")`);
  await until(`location.pathname === "/try" && !!${button("Start the demo")}`); await sleep(900);
  mark("try"); await click(button("Start the demo")); await until(`!!${button("Toon Time")}`); await sleep(3800);
  mark("open-video"); await click(button("Toon Time")); await until(`!!document.querySelector(".option")`);
  mark("question");
  const q = await c.run(`({ prompt: document.querySelector(".question h2").innerText, options: [...document.querySelectorAll(".option")].map(o => o.innerText) })`);
  const known = BANK.find((b) => b.prompt === q.prompt); if (!known) throw new Error("Unknown question: " + q.prompt);
  console.log(q.prompt, known.answer);
  await until(`!!document.querySelector(".option:not([disabled])")`); await until(`!window.__audio.some(a => !a.end)`); await sleep(500);
  mark("wrong"); await click(`[...document.querySelectorAll(".option")].find(o => o.innerText !== ${JSON.stringify(known.answer)})`); await sleep(2800);
  mark("right"); await click(`[...document.querySelectorAll(".option")].find(o => o.innerText === ${JSON.stringify(known.answer)})`); await until(`!!document.querySelector(".result")`); await sleep(4200);
  mark("back"); await click(`document.querySelector(".result button")`); await sleep(1500);
  mark("blocked"); await click(button("Shop Fast")); await sleep(4500);
  await keepAudio();
  mark("download"); await c.send("Page.navigate", { url: SITE }); await sleep(2500); mark("download-start");
  await scroll(`document.getElementById("app").getBoundingClientRect().top - 60`, 2600); await sleep(4500);
  mark("end");
  await c.send("Page.stopScreencast"); await sleep(400);
  writeFileSync("raw/site.json", JSON.stringify({ frames, marks, audio, question: q.prompt }, null, 1));
  const s = (frames.at(-1).t - frames[0].t) / 1000; console.log(`${frames.length} frames in ${s.toFixed(1)} s`);
} finally { await c.close(); }
