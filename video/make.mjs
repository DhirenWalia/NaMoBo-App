// Makes out/namobo-demo.mp4: draws every frame of scenes.js, mixes the sound and writes the file.
// Usage: node make.mjs             the whole video
//        node make.mjs sheet 1 5   only the frames at these seconds, on one picture, to check them
import { createServer } from "node:http";
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from "node:fs";
import path from "node:path";
import { openChrome } from "./cdp.mjs";

const { clipId } = await import("../web/convex/say.ts");
const site = JSON.parse(readFileSync("raw/site.json", "utf8")), voice = JSON.parse(readFileSync("raw/voice/timing.json", "utf8"));
const APP = "../android/app/src/main/assets/voice/";
const at = Object.fromEntries(site.marks.map((m) => [m.name, m.t]));
const scenes = [], sounds = [], captions = [], fx = []; let t = 0;
/** Adds a scene. `lead` is the wait before the narrator speaks, `tail` the wait after. */
function scene(name, { say = name, lead = 0.35, tail = 0.45, len, ...rest } = {}) {
  if (say) {
    const v = voice[say], from = t + lead; sounds.push({ src: `/raw/voice/${say}.wav`, at: from, who: "narrator", len: v.len });
    for (const s of v.segs) { const words = s.text.replace(/\bA I\b/g, "AI").split(" "), n = words.reduce((a, w) => a + w.length + 1, 0); let c = 0; captions.push({ at: from + s.from, end: from + s.to, words: words.map((w) => { const o = { w, at: from + s.from + (c / n) * (s.to - s.from) }; c += w.length + 1; return o; }) }); }
    len ??= lead + v.len + tail;
  }
  const s = { name, at: t, len, ...rest }; scenes.push(s); t += len; return s;
}
const tara = (from, to, base) => { for (const a of site.audio) if (a.t >= from && a.t < to) sounds.push({ src: "/voice/" + path.basename(a.src), at: base + (a.t - from) / 1000, who: "tara" }); };

scene("evening", { lead: 1.3 });
const more = scene("more", { lead: 0.25, tail: 0.35 }); more.off = more.at;
fx.push(["pop", more.at + 0.25], ["pop", more.at + 1.7]);
{ const s = scene("tears", { tail: 0.7 }); fx.push(["whoosh", s.at + 0.35], ["drop", s.at + 1.9], ["drop", s.at + 2.9]); }
{ const s = scene("whatif", { lead: 0.5, tail: 0.9 }); fx.push(["shimmer", s.at + 0.6], ["bloom", s.at + s.len - 0.55]); }
const dawn = t;
{ const s = scene("tara", { lead: 0.5, tail: 0.6 }); fx.push(["pop", s.at + 0.1]); for (let i = 0; i < 6; i++) fx.push(["note" + i, s.at + 1.75 + i * 0.08]); }
{ const stop = 0.4 + voice.watch.segs[1].to; const s = scene("watch", { lead: 0.4, stop }); s.from = at.question - 200 - stop * 1000; s.to = at.question - 200; fx.push(["bell", s.at + stop]); }
{ const from = at.question - 100, to = at.right + 3300; tara(from, to, t); const s = scene("question", { say: null, len: (to - from) / 1000, from, to, wrong: (at.wrong - from) / 1000 + 1, right: (at.right - from) / 1000 + 1 }); fx.push(["soft", s.at + s.wrong], ["win", s.at + s.right]); }
{ const s = scene("stars", { lead: 0.2, from: at.right + 3300, to: at.back + 1500 }); for (let i = 0; i < 6; i++) fx.push(["note" + i, s.at + 0.8 + i * 0.26]); }
{ const s = scene("blocked", { from: at.blocked + 300, to: at.download - 400 }); fx.push(["soft", s.at + 0.8], ["soft", s.at + 2.4]); }
{ const start = 26.7; const s = scene("phone", { lead: 0.2, len: 42.3 - start, start, brk: 31.8, win: 36.9, back: 39.6 }); sounds.push({ src: "/raw/voice/phone-question.wav", at: s.at + 32.0 - start, who: "tara" }); fx.push(["bell", s.at + s.brk - start], ["win", s.at + s.win - start]); }
{ // The phone app's own recordings, at 40 kbps, so the file size gives the length.
  const clip = (line) => { const f = `${clipId(line)}.mp3`; return { src: "/app-voice/" + f, len: statSync(APP + f).size * 8 / 40000 }; };
  const ask = clip("What is the plural of Fox?"), cheer = clip("You got it right! Wow, you are amazing!"), child = (statSync("raw/voice/child.wav").size - 44) / 48000;
  const askAt = 0.3 + voice.speak.len + 0.25, tap = askAt + ask.len + 0.15, said = tap + 0.65, heard = said + child + 0.35, win = heard + 1;
  const s = scene("speak", { lead: 0.3, len: win + 0.15 + cheer.len + 0.5, askAt, tap, said, heard, win, childLen: child });
  sounds.push({ src: ask.src, at: s.at + askAt, who: "tara" }, { src: "/raw/voice/child.wav", at: s.at + said, who: "child" }, { src: cheer.src, at: s.at + win + 0.15, who: "tara" });
  fx.push(["pop", s.at + tap], ["soft", s.at + heard], ["win", s.at + win]);
}
{ const s = scene("parent", { tail: 0.8 }); fx.push(["pop", s.at + 0.1]); }
{ const s = scene("plan", { tail: 0.9 }); for (let i = 0; i < 4; i++) fx.push(["pop", s.at + 0.15 + i * 0.2]); fx.push(["bell", s.at + 3.1]); }
{ const s = scene("tech", { tail: 0.5 }); s.cues = voice.tech.segs.filter((x) => /Convex|Mastra|Sentry/.test(x.text)).map((x) => 0.2 + x.from); s.cues.forEach((c) => fx.push(["pop", s.at + c])); }
{ const s = scene("end", { lead: 0.7, tail: 0.9 }); fx.push(["shimmer", s.at + 1.8]); }
{ const s = scene("last", { lead: 0.5, tail: 2.4 }); fx.push(["bloom", s.at]); }
const plan = { scenes, sounds, captions, fx, dawn, total: t, frames: site.frames, phone: JSON.parse(readFileSync("raw/phone.json", "utf8")) };

function page() {
  const W = 1920, H = 1080, FPS = 30, cv = document.querySelector("canvas"), g = cv.getContext("2d", { alpha: false });
  let plan, paint, film = null, filmAt = -1, clip = null, clipAt = -1; const assets = { film: () => film, phone: () => clip };
  const index = (ms, list) => { let a = 0, b = list.length - 1; while (a < b) { const m = (a + b + 1) >> 1; list[m].t <= ms ? (a = m) : (b = m - 1); } return a; };
  async function ready(time) {
    const s = plan.scenes.findLast((x) => x.at <= time) ?? plan.scenes[0], p = time - s.at;
    if (s.from) { const i = index(Math.min(s.to, s.from + p * 1000), plan.frames); if (i !== filmAt) { film?.close(); film = await createImageBitmap(await (await fetch("/raw/site/" + plan.frames[i].f)).blob()); filmAt = i; } }
    if (s.start) { const i = index(s.start + p + 0.001, plan.phone); if (i !== clipAt) { clip?.close(); clip = await createImageBitmap(await (await fetch("/raw/phone/" + plan.phone[i].f)).blob()); clipAt = i; } }
  }

  // ---- sound
  async function mixSound(ac, clips) {
    const rate = ac.sampleRate, total = plan.total, out = ac.createDynamicsCompressor(); out.threshold.value = -8; out.ratio.value = 6; out.attack.value = 0.004; out.connect(ac.destination);
    const room = ac.createConvolver(), ir = ac.createBuffer(2, rate * 2.6, rate); let seed = 7; const noise = () => ((seed = (seed * 16807) % 2147483647) / 2147483647) * 2 - 1;
    for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); let lp = 0; for (let i = 0; i < d.length; i++) { lp += (noise() - lp) * 0.35; d[i] = lp * Math.exp((-i / rate) * 2.6); } } room.buffer = ir; const wet = ac.createGain(); wet.gain.value = 0.9; room.connect(wet).connect(out);
    const gain = (v, ...to) => { const n = ac.createGain(); n.gain.value = v; for (const x of to) n.connect(x); return n; };
    // The narrator: warmer low end, softer top, a touch of room.
    const low = ac.createBiquadFilter(), high = ac.createBiquadFilter(), press = ac.createDynamicsCompressor(); low.type = "lowshelf"; low.frequency.value = 210; low.gain.value = 3; high.type = "highshelf"; high.frequency.value = 5200; high.gain.value = -3.5; press.threshold.value = -24; press.ratio.value = 3; press.attack.value = 0.01;
    low.connect(high).connect(press); press.connect(gain(1.25, out)); press.connect(gain(0.05, room));
    const taraIn = gain(0.95, out, gain(0.05, room));
    for (const c of clips) { const n = ac.createBufferSource(); n.buffer = c.buf; n.connect(c.who === "narrator" ? low : taraIn); n.start(c.at); }

    // The music gets quieter whenever someone speaks.
    const music = gain(0.95), duck = gain(1, out, gain(0.5, room)); music.connect(duck);
    const spoken = clips.map((c) => [c.at, c.at + c.buf.duration]).sort((a, b) => a[0] - b[0]); duck.gain.setValueAtTime(1, 0); let last = -9;
    for (const [a, b] of spoken) { if (a - last > 0.9) { duck.gain.setTargetAtTime(0.42, Math.max(0, a - 0.25), 0.12); } else duck.gain.cancelScheduledValues(last); duck.gain.setTargetAtTime(1, b + 0.15, 0.35); last = b + 0.15; }
    const hz = (m) => 440 * 2 ** ((m - 69) / 12);
    /** A felt-piano sort of note: a few soft overtones that fade at different speeds. */
    const key = (m, when, vol, to = music, hold = 2.6) => { if (when >= total) return; for (const [k, a, d] of [[1, 1, 1], [2, 0.32, 0.6], [3, 0.1, 0.35], [4.01, 0.04, 0.2]]) { const o = ac.createOscillator(), n = ac.createGain(); o.frequency.value = hz(m) * k; n.gain.setValueAtTime(0, when); n.gain.linearRampToValueAtTime(vol * a, when + 0.012); n.gain.exponentialRampToValueAtTime(0.0001, when + hold * d); o.connect(n).connect(to); o.start(when); o.stop(when + hold * d + 0.05); } };
    const box = (m, when, vol, to = music) => { for (const [k, a, d] of [[1, 1, 1.4], [4, 0.18, 0.5]]) { const o = ac.createOscillator(), n = ac.createGain(); o.frequency.value = hz(m) * k; n.gain.setValueAtTime(0, when); n.gain.linearRampToValueAtTime(vol * a, when + 0.004); n.gain.exponentialRampToValueAtTime(0.0001, when + d); o.connect(n).connect(to); o.start(when); o.stop(when + d + 0.05); } };
    const pad = (notes, when, len, vol) => { for (const m of notes) for (const det of [-5, 5]) { const o = ac.createOscillator(), f = ac.createBiquadFilter(), n = ac.createGain(); o.type = "triangle"; o.frequency.value = hz(m); o.detune.value = det; f.frequency.value = 900; n.gain.setValueAtTime(0, when); n.gain.linearRampToValueAtTime(vol, when + len * 0.35); n.gain.linearRampToValueAtTime(0, when + len * 1.2); o.connect(f).connect(n).connect(music); o.start(when); o.stop(when + len * 1.2 + 0.05); } };
    // Lonely at first (A minor), then warm (C major) once the star lands, fuller for the ending.
    const SAD = [[45, 60, 64, 69], [41, 57, 60, 65], [48, 55, 64, 67], [43, 55, 59, 62]], bar = plan.dawn / Math.round(plan.dawn / 3.4);
    for (let b = 0; b * bar < plan.dawn - 0.1; b++) { const c = SAD[b % 4], w = b * bar; pad(c.slice(1), w, bar, 0.018); key(c[0], w, 0.17, music, 3.4); [1, 2, 3, 2].forEach((n, i) => key(c[n] + (i === 3 ? 12 : 0), w + ((i + 1) * bar) / 5, 0.085)); }
    const WARM = [[48, 60, 64, 67, 72], [43, 59, 62, 67, 74], [45, 60, 64, 69, 72], [41, 57, 60, 65, 72]], TUNE = [[76, 0], [79, 1.5], [84, 3], [83, 4], [79, 6], [81, 8], [79, 9.5], [76, 11], [77, 12], [76, 14], [74, 15]], beat = 60 / 88;
    const endAt = plan.total - 4.6; let n = 0;
    for (let w = plan.dawn; w < endAt; w += beat * 4, n++) { const c = WARM[n % 4]; pad(c.slice(1, 4), w, beat * 4, 0.014); key(c[0], w, 0.17); key(c[0] + 7, w + beat * 2, 0.08); [1, 2, 3, 4, 3, 2, 3, 2].forEach((k, i) => w + i * beat * 0.5 < endAt && key(c[k], w + i * beat * 0.5, i % 4 === 0 ? 0.085 : 0.055, music, 1.5)); if (n % 4 === 0 && n % 8 < 8) for (const [m, q] of TUNE) if (w + q * beat < endAt) box(m, w + q * beat, 0.06); }
    [36, 48, 55, 60, 64, 67, 72, 76, 84].forEach((m, i) => key(m, endAt + 0.05 + i * 0.09, 0.12, music, 5)); pad([60, 64, 67, 72], endAt, 3.6, 0.02);

    // Small sounds.
    const sfx = gain(0.5, out, gain(0.35, room)), sweep = (when, a, b, d, vol, type = "sine") => { const o = ac.createOscillator(), n = ac.createGain(); o.type = type; o.frequency.setValueAtTime(a, when); o.frequency.exponentialRampToValueAtTime(b, when + d); n.gain.setValueAtTime(0, when); n.gain.linearRampToValueAtTime(vol, when + 0.01); n.gain.exponentialRampToValueAtTime(0.0001, when + d); o.connect(n).connect(sfx); o.start(when); o.stop(when + d + 0.05); };
    const hiss = (when, d, f, vol) => { const b = ac.createBuffer(1, rate * d, rate), x = b.getChannelData(0); for (let i = 0; i < x.length; i++) x[i] = noise() * Math.sin((i / x.length) * Math.PI) ** 2; const s = ac.createBufferSource(), q = ac.createBiquadFilter(), n = gain(vol, sfx); s.buffer = b; q.type = "bandpass"; q.frequency.setValueAtTime(f, when); q.frequency.exponentialRampToValueAtTime(f * 3, when + d); q.Q.value = 0.8; s.connect(q).connect(n); s.start(when); };
    const SCALE = [72, 76, 79, 84, 88, 91];
    for (const [k, w] of plan.fx) { if (k === "pop") sweep(w, 380, 760, 0.13, 0.22); else if (k === "whoosh") hiss(w, 1, 400, 0.5); else if (k === "drop") sweep(w, 1500, 700, 0.22, 0.1); else if (k === "soft") sweep(w, 420, 300, 0.25, 0.18, "triangle"); else if (k === "bell") [79, 84].forEach((m, i) => box(m, w + i * 0.13, 0.2, sfx)); else if (k === "win") [72, 76, 79, 84, 88].forEach((m, i) => box(m, w + i * 0.08, 0.2, sfx)); else if (k === "shimmer") for (let i = 0; i < 14; i++) box(84 + [0, 4, 7, 12, 16][i % 5], w + i * 0.16, 0.045 + i * 0.003, sfx); else if (k === "bloom") { hiss(w, 0.9, 500, 0.4); [60, 67, 72, 76, 79, 84].forEach((m, i) => box(m, w + 0.1 + i * 0.05, 0.14, sfx)); } else if (k.startsWith("note")) box(SCALE[k.at(-1)], w, 0.15, sfx); }
    return ac.startRendering();
  }

  // ---- MP4
  const join = (...a) => { const n = new Uint8Array(a.reduce((s, x) => s + x.length, 0)); let p = 0; for (const x of a) { n.set(x, p); p += x.length; } return n; };
  const u32 = (...v) => { const b = new DataView(new ArrayBuffer(v.length * 4)); v.forEach((x, i) => b.setUint32(i * 4, x)); return new Uint8Array(b.buffer); }, u16 = (...v) => new Uint8Array(v.flatMap((x) => [x >> 8 & 255, x & 255])), str = (s) => new TextEncoder().encode(s);
  const atom = (name, ...a) => { const d = join(...a); return join(u32(d.length + 8), str(name), d); };
  const MATRIX = u32(0x10000, 0, 0, 0, 0x10000, 0, 0, 0, 0x40000000);
  function mp4(v, a) {
    const ftyp = atom("ftyp", str("isom"), u32(512), str("isomiso2avc1mp41")), secs = plan.total;
    // Each chunk is about a second of one track, with the two tracks taking turns.
    const chunks = [], group = (tr, per) => { for (let i = 0; i < tr.data.length; i += per) chunks.push({ tr, i, n: Math.min(per, tr.data.length - i), t: i * tr.step / tr.scale }); }; group(v, 30); group(a, 47); chunks.sort((p, q) => p.t - q.t);
    const build = (base) => {
      let p = base; for (const c of chunks) { c.pos = p; for (let k = 0; k < c.n; k++) p += c.tr.data[c.i + k].length; }
      const track = (tr, id) => {
        const mine = chunks.filter((c) => c.tr === tr), units = tr.data.length * tr.step, stsc = []; mine.forEach((c, i) => { if (!i || c.n !== mine[i - 1].n) stsc.push(i + 1, c.n, 1); });
        return atom("trak", atom("tkhd", u32(3, 0, 0, id, 0, Math.round(secs * 1000), 0, 0), u16(0, 0, tr.audio ? 256 : 0, 0), MATRIX, u32(tr.audio ? 0 : W << 16, tr.audio ? 0 : H << 16)),
          atom("mdia", atom("mdhd", u32(0, 0, 0, tr.scale, units), u16(0x55c4, 0)), atom("hdlr", u32(0, 0), str(tr.audio ? "soun" : "vide"), u32(0, 0, 0), new Uint8Array(1)),
            atom("minf", tr.audio ? atom("smhd", u32(0, 0)) : atom("vmhd", u32(1, 0, 0)), atom("dinf", atom("dref", u32(0, 1), atom("url ", u32(1)))),
              atom("stbl", atom("stsd", u32(0, 1), tr.entry), atom("stts", u32(0, 1, tr.data.length, tr.step)), ...(tr.keys ? [atom("stss", u32(0, tr.keys.length, ...tr.keys))] : []), atom("stsc", u32(0, stsc.length / 3, ...stsc)), atom("stsz", u32(0, 0, tr.data.length, ...tr.data.map((d) => d.length))), atom("stco", u32(0, mine.length, ...mine.map((c) => c.pos)))))));
      };
      return atom("moov", atom("mvhd", u32(0, 0, 0, 1000, Math.round(secs * 1000), 0x10000), u16(256, 0), u32(0, 0), MATRIX, u32(0, 0, 0, 0, 0, 0, 3)), track(v, 1), track(a, 2));
    };
    const size = build(0).length, moov = build(ftyp.length + size + 8), body = chunks.flatMap((c) => c.tr.data.slice(c.i, c.i + c.n)), n = body.reduce((s, d) => s + d.length, 0);
    return new Blob([ftyp, moov, u32(n + 8), str("mdat"), ...body]);
  }
  const bytes = (c) => { const b = new Uint8Array(c.byteLength); c.copyTo(b); return b; };

  window.start = async (p, sheet) => {
    plan = p; await Promise.all(["600 40px Baloo", "800 40px Baloo", "400 40px Mukta", "600 40px Mukta"].map((f) => document.fonts.load(f, "Aa’“")));
    const N = Math.round(plan.total * FPS), rate = 48000, ac = new OfflineAudioContext(2, Math.ceil(plan.total * rate), rate);
    const clips = await Promise.all(plan.sounds.map(async (s) => ({ ...s, buf: await ac.decodeAudioData(await (await fetch(s.src)).arrayBuffer()) })));
    plan.taraTalk = clips.filter((c) => c.who === "tara").map((c) => [c.at + 0.08, c.at + c.buf.duration - 0.25]); paint = window.makeScenes(g, plan, assets);
    if (sheet) { const cols = 4, w = 480, s = document.createElement("canvas"); s.width = w * cols; s.height = 270 * Math.ceil(sheet.length / cols); const q = s.getContext("2d"); for (const [i, x] of sheet.entries()) { await ready(x); paint(x); q.drawImage(cv, (i % cols) * w, Math.floor(i / cols) * 270, w, 270); q.fillStyle = "#f0f"; q.font = "18px sans-serif"; q.fillText(x.toFixed(1), (i % cols) * w + 6, Math.floor(i / cols) * 270 + 20); } return s.toDataURL("image/jpeg", 0.88); }
    const mixing = mixSound(ac, clips), v = { data: [], keys: [], step: 1000, scale: 30000 }, a = { data: [], step: 1024, scale: rate, audio: true }; let bad = null;
    const ve = new VideoEncoder({ error: (e) => (bad = e), output: (c, m) => { if (m?.decoderConfig?.description) v.avcc = new Uint8Array(m.decoderConfig.description.slice?.(0) ?? m.decoderConfig.description.buffer); v.data.push(bytes(c)); if (c.type === "key") v.keys.push(v.data.length); } });
    ve.configure({ codec: "avc1.640028", width: W, height: H, bitrate: 5e6, framerate: FPS, avc: { format: "avc" } });
    for (let i = 0; i < N && !bad; i++) { await ready(i / FPS); paint(i / FPS);
      // Players expect video colours squeezed into 16 to 235, and the encoder does not do it. This wash does.
      g.fillStyle = "rgba(113,113,113,.1412)"; g.fillRect(0, 0, W, H);
      const f = new VideoFrame(cv, { timestamp: (i * 1e6) / FPS, duration: 1e6 / FPS }); ve.encode(f, { keyFrame: i % 60 === 0 }); f.close(); while (ve.encodeQueueSize > 4) await new Promise((r) => setTimeout(r, 2)); window.progress = i / N; }
    await ve.flush(); if (bad) throw bad;
    // Bring the loudest moment just under the limit, so nothing crackles.
    const sound = await mixing, sides = [0, 1].map((c) => sound.getChannelData(c)); let peak = 0; for (const d of sides) for (const x of d) peak = Math.max(peak, Math.abs(x)); for (const d of sides) for (let i = 0; i < d.length; i++) d[i] *= 0.89 / peak;
    const loud = (from, to) => { let q = 0; for (let i = Math.floor(from * rate); i < to * rate; i++) q += sides[0][i] ** 2; return +(10 * Math.log10(q / ((to - from) * rate))).toFixed(1); };
    const levels = { narrator: clips.filter((c) => c.who === "narrator").map((c) => loud(c.at, c.at + c.buf.duration)), child: clips.filter((c) => c.who === "child").map((c) => loud(c.at, c.at + c.buf.duration)), tara: clips.filter((c) => c.who === "tara").map((c) => loud(c.at, c.at + c.buf.duration)), musicAlone: [loud(0.2, 1.2), loud(plan.total - 2.3, plan.total - 1)] };
    const ae = new AudioEncoder({ error: (e) => (bad = e), output: (c, m) => { if (m?.decoderConfig?.description) a.asc = new Uint8Array(m.decoderConfig.description.slice?.(0) ?? m.decoderConfig.description.buffer); a.data.push(bytes(c)); } });
    ae.configure({ codec: "mp4a.40.2", sampleRate: rate, numberOfChannels: 2, bitrate: 160000 });
    for (let i = 0; i < sound.length; i += 4800) { const n = Math.min(4800, sound.length - i), d = new Float32Array(n * 2); d.set(sound.getChannelData(0).subarray(i, i + n)); d.set(sound.getChannelData(1).subarray(i, i + n), n); ae.encode(new AudioData({ format: "f32-planar", sampleRate: rate, numberOfFrames: n, numberOfChannels: 2, timestamp: (i / rate) * 1e6, data: d })); }
    await ae.flush();
    if (bad) throw bad;
    v.entry = atom("avc1", u32(0), u16(0, 1), u32(0, 0, 0, 0), u16(W, H), u32(0x480000, 0x480000, 0), u16(1), new Uint8Array(32), u16(24, 0xffff), atom("avcC", v.avcc), atom("colr", str("nclx"), u16(1, 1, 1), new Uint8Array(1)));
    const L = a.asc.length; a.entry = atom("mp4a", u32(0), u16(0, 1), u32(0, 0), u16(2, 16, 0, 0), u32(rate * 65536), atom("esds", u32(0), new Uint8Array([3, 23 + L, 0, 2, 0, 4, 15 + L, 0x40, 0x15, 0, 0, 0]), u32(160000, 160000), new Uint8Array([5, L]), a.asc, new Uint8Array([6, 1, 2])));
    await fetch("/save", { method: "POST", body: mp4(v, a) }); return { frames: v.data.length, wanted: N, audio: a.data.length, peakBefore: +peak.toFixed(2), levels };
  };
}
const css = readFileSync("fonts.css", "utf8");
const html = `<meta charset=utf-8><style>${css}</style><canvas width=1920 height=1080></canvas><script src=/scenes.js></script><script>(${page})()</script>`;
mkdirSync("out", { recursive: true });
const TYPE = { ".js": "text/javascript", ".mp4": "video/mp4", ".woff2": "font/woff2" };
const server = createServer((q, r) => {
  if (q.method === "POST") { const b = []; q.on("data", (d) => b.push(d)); q.on("end", () => { writeFileSync("out/namobo-demo.mp4", Buffer.concat(b)); r.end(); }); return; }
  const u = decodeURIComponent(q.url.split("?")[0]);
  if (u === "/") { r.setHeader("Content-Type", "text/html"); return r.end(html); }
  const f = u.startsWith("/voice/") ? "../web/public" + u : u.startsWith("/app-voice/") ? APP + u.slice(11) : "." + u;
  if (u.includes("..") || !existsSync(f)) { r.statusCode = 404; return r.end(); }
  if (TYPE[path.extname(f)]) r.setHeader("Content-Type", TYPE[path.extname(f)]);
  r.end(readFileSync(f));
});
await new Promise((r) => server.listen(0, "127.0.0.1", r));
const c = await openChrome();
try {
  await c.send("Page.enable"); await c.send("Page.navigate", { url: `http://127.0.0.1:${server.address().port}/` });
  for (let i = 0; i < 50 && !(await c.run("!!window.start")); i++) await new Promise((r) => setTimeout(r, 100));
  console.log(scenes.map((s) => `${s.at.toFixed(1)} ${s.name}`).join(", "), "| total", t.toFixed(1));
  if (process.argv[2] === "sheet") { const img = await c.run(`start(${JSON.stringify(plan)}, ${JSON.stringify(process.argv.slice(3).map(Number))})`); writeFileSync("raw/sheet.jpg", Buffer.from(img.split(",")[1], "base64")); }
  else { const began = Date.now(), tell = setInterval(async () => console.log(`${((Date.now() - began) / 1000).toFixed(0)} s: ${((await c.run("window.progress ?? 0")) * 100).toFixed(0)}% drawn`), 10000); tell.unref(); console.log(await c.run(`start(${JSON.stringify(plan)})`), ((Date.now() - began) / 1000).toFixed(0) + " s to make"); clearInterval(tell); }
} finally { await c.close(); server.close(); }
