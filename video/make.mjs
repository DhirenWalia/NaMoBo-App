// Puts the footage, Tara's recordings and the narrator together as out/namobo-demo.mp4.
// The parent page (raw/parent.png) and phone clip (raw/phone.mp4) are included once those files exist.
import { createServer } from "node:http";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import path from "node:path";
import { openChrome } from "./cdp.mjs";
import { NARRATION } from "./script.mjs";

const site = JSON.parse(readFileSync("raw/site.json", "utf8"));
const at = Object.fromEntries(site.marks.map((m) => [m.name, m.t]));
const wav = (n) => { const b = readFileSync(`raw/voice/${n}.wav`); return (b.length - 44) / b.readUInt32LE(28); };
const shots = [], sounds = [], captions = []; let t = 0;
const film = (from, to, { min = 0, speed = 1 } = {}) => { const len = Math.max((to - from) / 1000 / speed, min); shots.push({ kind: "film", at: t, len, from, to, speed }); t += len; };
const say = (name, when) => { sounds.push({ src: `/raw/voice/${name}.wav`, at: when, gain: 1 }); captions.push({ text: NARRATION[name].replace("A I coach", "AI coach"), at: when, len: wav(name) + 0.3 }); };
const tara = (from, to, base) => { for (const a of site.audio) if (a.t >= from && a.t < to) sounds.push({ src: "/voice/" + path.basename(a.src), at: base + (a.t - from) / 1000, gain: 0.95 }); };
const talk = (name, from, to, o = {}) => { say(name, t + 0.4); film(from, to, { min: wav(name) + 0.9, ...o }); };

talk("home", at.home, at.try - 1500);
talk("try", at.try + 900, at["open-video"] + 1400);
talk("video", at["open-video"] + 1400, at.question - 100, { speed: 1.25 });
{ const to = at.right + 3900, b = t; tara(at.question - 100, to, b); film(at.question - 100, to); }
talk("stars", at.right + 3900, at.blocked - 100, { speed: 0.8 });
talk("blocked", at.blocked, at.download - 200);
if (existsSync("raw/parent.png")) { say("parent", t + 0.4); shots.push({ kind: "image", src: "/raw/parent.png", at: t, len: wav("parent") + 3 }); t += wav("parent") + 3; }
if (existsSync("raw/phone.mp4")) { const { len, start } = JSON.parse(readFileSync("raw/phone.json", "utf8")); say("phone", t + 0.4); shots.push({ kind: "phone", src: "/raw/phone.mp4", at: t, len, start }); sounds.push(...(JSON.parse(readFileSync("raw/phone.json", "utf8")).sounds ?? []).map((s) => ({ ...s, at: t + s.at, gain: 0.95 }))); t += len; }
say("tech", t + 0.4); shots.push({ kind: "tech", at: t, len: wav("tech") + 1 }); t += wav("tech") + 1;
talk("end", at["download-start"], at.end, { min: 7 });
const plan = { shots, sounds, captions, total: t, frames: site.frames };

function page() {
  const W = 1920, H = 1080, cv = document.querySelector("canvas"), g = cv.getContext("2d", { alpha: false });
  const image = (src) => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = () => no(new Error("missing " + src)); i.src = src; });
  window.build = async (plan) => {
    await Promise.all(["700 90px Baloo", "600 40px Mukta"].map((f) => document.fonts.load(f)));
    const ac = new AudioContext({ sampleRate: 48000 }), out = ac.createMediaStreamDestination();
    await ac.resume();
    const clips = await Promise.all(plan.sounds.map(async (s) => ({ ...s, buf: await ac.decodeAudioData(await (await fetch(s.src)).arrayBuffer()) })));
    for (const s of plan.shots) { if (s.kind === "image") s.img = await image(s.src); if (s.kind === "phone") { s.vid = document.createElement("video"); s.vid.muted = true; s.vid.src = URL.createObjectURL(await (await fetch(s.src)).blob()); await new Promise((r) => (s.vid.oncanplaythrough = r)); s.vid.currentTime = s.start; } }
    const cache = new Map();
    const index = (ms) => { let a = 0, b = plan.frames.length - 1; while (a < b) { const m = (a + b + 1) >> 1; plan.frames[m].t <= ms ? (a = m) : (b = m - 1); } return a; };
    const want = (time) => { const s = plan.shots.findLast((x) => x.at <= time); return s?.kind === "film" ? index(Math.min(s.to, s.from + (time - s.at) * 1000 * s.speed)) : -1; };
    const load = (i) => { if (i >= 0 && !cache.has(i)) cache.set(i, fetch("/raw/site/" + plan.frames[i].f).then((r) => r.blob()).then(createImageBitmap).then((b) => (cache.set(i, b), b))); };
    const ahead = (time) => { const keep = new Set(); for (let d = 0; d < 2.5; d += 1 / 30) { const i = want(time + d); if (i >= 0) { keep.add(i); load(i); } } for (const [k, v] of cache) if (!keep.has(k) && k !== shown) { if (v.close) { v.close(); cache.delete(k); } } };
    const round = (x, y, w, h, r) => { g.beginPath(); g.roundRect(x, y, w, h, r); };
    const wrap = (text, max) => { const lines = [""]; for (const w of text.split(" ")) { const l = lines.at(-1), n = l ? l + " " + w : w; g.measureText(n).width > max && l ? lines.push(w) : (lines[lines.length - 1] = n); } return lines; };
    let shown = -1, late = 0;
    const draw = (time) => {
      const s = plan.shots.findLast((x) => x.at <= time) ?? plan.shots[0], p = time - s.at;
      if (s.kind === "film") { const i = want(time), b = cache.get(i); if (b?.close) { g.drawImage(b, 0, 0, W, H); shown = i; } else late++; }
      else {
        g.fillStyle = "#07635d"; g.fillRect(0, 0, W, H); g.textBaseline = "alphabetic";
        if (s.kind === "image") { const k = Math.min(1640 / s.img.width, 860 / s.img.height), w = s.img.width * k, h = s.img.height * k; g.save(); round((W - w) / 2, 50, w, h, 28); g.clip(); g.drawImage(s.img, (W - w) / 2, 50, w, h); g.restore(); }
        if (s.kind === "phone") { if (s.vid.paused) void s.vid.play(); const h = 900, w = (h * s.vid.videoWidth) / s.vid.videoHeight; g.fillStyle = "#2b1a10"; round((W - w) / 2 - 14, 26, w + 28, h + 28, 50); g.fill(); g.save(); round((W - w) / 2, 40, w, h, 38); g.clip(); g.drawImage(s.vid, (W - w) / 2, 40, w, h); g.restore(); }
        if (s.kind === "tech") {
          g.fillStyle = "#fff8ea"; g.font = "700 84px Baloo"; g.textAlign = "center"; g.fillText("What runs behind it", W / 2, 210);
          [["Convex", "Answers, stars and phone totals, live", 0.3], ["Mastra", "Plans the questions and writes the weekly note", 4.1], ["Sentry", "Reports errors, without personal details", 7]].forEach(([n, d, when], i) => {
            const a = Math.max(0, Math.min(1, (p - when) / 0.4)); g.globalAlpha = a; const x = 150 + i * 555, y = 320 + (1 - a) * 30;
            g.fillStyle = "#fff8ea"; round(x, y, 510, 400, 32); g.fill(); g.fillStyle = ["#ffd45e", "#a9dcf2", "#ffb9ae"][i]; round(x + 40, y + 44, 90, 14, 7); g.fill();
            g.fillStyle = "#2b1a10"; g.textAlign = "left"; g.font = "700 72px Baloo"; g.fillText(n, x + 40, y + 150); g.font = "400 38px Mukta"; wrap(d, 430).forEach((l, j) => g.fillText(l, x + 40, y + 220 + j * 52));
          }); g.globalAlpha = 1;
        }
      }
      const c = plan.captions.find((x) => time >= x.at && time < x.at + x.len);
      if (c) { g.font = "600 40px Mukta"; g.textAlign = "center"; g.textBaseline = "middle"; const ls = wrap(c.text, 1400), w = Math.max(...ls.map((l) => g.measureText(l).width)) + 70, h = ls.length * 54 + 28, y = H - 34 - h; g.fillStyle = "#1d110ae6"; round((W - w) / 2, y, w, h, 20); g.fill(); g.fillStyle = "#fff"; ls.forEach((l, j) => g.fillText(l, W / 2, y + 43 + j * 54)); }
      const f = Math.min(1, time / 0.4, (plan.total - time) / 0.6); if (f < 1) { g.fillStyle = `rgba(0,0,0,${1 - Math.max(0, f)})`; g.fillRect(0, 0, W, H); }
    };
    ahead(0); await Promise.all([...cache.values()]); draw(0);
    const stream = new MediaStream([...cv.captureStream(30).getVideoTracks(), ...out.stream.getAudioTracks()]);
    const rec = new MediaRecorder(stream, { mimeType: "video/mp4;codecs=avc1.640028,mp4a.40.2", videoBitsPerSecond: 7e6, audioBitsPerSecond: 160e3 });
    const parts = []; rec.ondataavailable = (e) => e.data.size && parts.push(e.data);
    const done = new Promise((r) => (rec.onstop = r)); rec.start(1000);
    const t0 = ac.currentTime + 0.15; for (const c of clips) { const n = ac.createBufferSource(), v = ac.createGain(); n.buffer = c.buf; v.gain.value = c.gain; n.connect(v).connect(out); n.start(t0 + c.at); }
    let drawn = 0;
    await new Promise((r) => { const id = setInterval(() => { const now = Math.max(0, ac.currentTime - t0); if (now >= plan.total) { clearInterval(id); return r(); } ahead(now); draw(now); drawn++; }, 1000 / 30); });
    rec.stop(); await done;
    await fetch("/save", { method: "POST", body: new Blob(parts) });
    return { drawn, late, seconds: plan.total };
  };
}
const html = `<style>@font-face{font-family:Baloo;src:url(/font/baloo_2.ttf);font-weight:400 800}@font-face{font-family:Mukta;src:url(/font/mukta.ttf);font-weight:200 800}</style><canvas width=1920 height=1080></canvas><script>(${page})()</script>`;
const FONT = "../android/app/src/main/res/font";
mkdirSync("out", { recursive: true });
const server = createServer((q, r) => {
  if (q.method === "POST") { const b = []; q.on("data", (d) => b.push(d)); q.on("end", () => { writeFileSync("out/namobo-demo.mp4", Buffer.concat(b)); r.end(); }); return; }
  const u = decodeURIComponent(q.url.split("?")[0]);
  if (u === "/") { r.setHeader("Content-Type", "text/html"); return r.end(html); }
  const f = u.startsWith("/voice/") ? "../web/public" + u : u.startsWith("/font/") ? FONT + u.slice(5) : "." + u;
  if (u.includes("..") || !existsSync(f)) { r.statusCode = 404; return r.end(); }
  if (f.endsWith(".mp4")) r.setHeader("Content-Type", "video/mp4");
  r.end(readFileSync(f));
});
await new Promise((r) => server.listen(0, "127.0.0.1", r));
const c = await openChrome(["--disable-background-timer-throttling"]);
try {
  await c.send("Page.enable"); await c.send("Page.navigate", { url: `http://127.0.0.1:${server.address().port}/` });
  for (let i = 0; i < 40 && !(await c.run("!!window.build")); i++) await new Promise((r) => setTimeout(r, 100));
  console.log(shots.map((s) => `${s.at.toFixed(1)} ${s.kind}`).join(", "));
  console.log(await c.run(`build(${JSON.stringify(plan)})`));
} finally { await c.close(); server.close(); }
