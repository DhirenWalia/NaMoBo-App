// Everything that is drawn. Each frame depends only on its time, so any moment can be drawn on its own.
/* global window, Path2D */
const W = 1920, H = 1080, TAU = Math.PI * 2;
const INK = "#3b2416", CREAM = "#f7ebdc", TEAL = "#0b6b64", SUN = "#ffc531", PINK = "#c2417a", ORANGE = "#ff8a1f", GREEN = "#6fb35d";
const PAPER = [SUN, PINK, "#0e8c87", ORANGE, GREEN];
const clamp = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x));
const mix = (a, b, k) => a + (b - a) * k;
const step = (t, a, d = 0.5) => clamp((t - a) / d);
const ease = (k) => 1 - (1 - k) ** 3;
const smooth = (k) => k * k * (3 - 2 * k);
const back = (k) => (k <= 0 ? 0 : k >= 1 ? 1 : 1 + 2.7 * (k - 1) ** 3 + 1.7 * (k - 1) ** 2);
const spring = (k) => (k <= 0 ? 0 : 1 - Math.exp(-6 * k) * Math.cos(11 * k));
const rnd = (i) => { const x = Math.sin(i * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); };

window.makeScenes = (g, plan, assets) => {
  const S = Object.fromEntries(plan.scenes.map((s) => [s.name, s]));
  const at = (x, y, fn, { r = 0, s = 1, sx = 1, sy = 1, a = 1 } = {}) => { g.save(); g.translate(x, y); g.rotate(r); g.scale(s * sx, s * sy); g.globalAlpha *= clamp(a); fn(); g.restore(); };
  const box = (x, y, w, h, r, fill, stroke, lw = 4) => { g.beginPath(); g.roundRect(x, y, w, h, r); if (fill) { g.fillStyle = fill; g.fill(); } if (stroke) { g.strokeStyle = stroke; g.lineWidth = lw; g.stroke(); } };
  const dot = (x, y, r, fill) => { g.beginPath(); g.arc(x, y, r, 0, TAU); g.fillStyle = fill; g.fill(); };
  const glow = (x, y, r, rgb, a) => { const q = g.createRadialGradient(x, y, 0, x, y, r); q.addColorStop(0, `rgba(${rgb},${a})`); q.addColorStop(1, `rgba(${rgb},0)`); g.fillStyle = q; g.fillRect(x - r, y - r, r * 2, r * 2); };
  const text = (s, x, y, size, { w = 800, f = "Baloo", c = INK, al = "center" } = {}) => { g.font = `${w} ${size}px ${f}`; g.textAlign = al; g.textBaseline = "alphabetic"; g.fillStyle = c; g.fillText(s, x, y); };
  const shadow = (fn, blur = 50, y = 24, c = "rgba(40,20,5,.28)") => { g.save(); g.shadowColor = c; g.shadowBlur = blur; g.shadowOffsetY = y; fn(); g.restore(); };

  // ---- characters
  const BODY = new Path2D("M50 8c3 0 5 2 7 6l8 17 19 3c8 1 10 8 5 13L75 61l3 19c1 8-5 12-12 8L50 79l-16 9c-7 4-13 0-12-8l3-19L11 47c-5-5-3-12 5-13l19-3 8-17c2-4 4-6 7-6z");
  /** talk: 0 to 1 opens the mouth. mood: happy, joy or think. */
  function tara(x, y, size, t, { mood = "happy", talk = 0, r = 0, squash = 0, a = 1, look = 0 } = {}) {
    at(x, y, () => {
      g.translate(-50, -50); shadow(() => { g.fillStyle = SUN; g.fill(BODY); }, 30, 10, "rgba(120,70,0,.3)");
      const q = g.createLinearGradient(20, 10, 80, 90); q.addColorStop(0, "#ffd75e"); q.addColorStop(1, "#ffb81f"); g.fillStyle = q; g.fill(BODY); g.strokeStyle = "#e0a200"; g.lineWidth = 2; g.stroke(BODY);
      const blink = t % 3.1 < 0.13; g.strokeStyle = g.fillStyle = INK; g.lineCap = "round"; g.lineWidth = 3;
      for (const ex of [39, 61]) { if (mood === "joy") { g.beginPath(); g.moveTo(ex - 4, 49); g.quadraticCurveTo(ex, 43, ex + 4, 49); g.stroke(); } else { g.fillStyle = INK; g.beginPath(); g.ellipse(ex + look, 48, 3.8, blink ? 0.6 : 3.8, 0, 0, TAU); g.fill(); if (!blink) dot(ex + look + 1.3, 46.6, 1.2, "#fff"); } }
      g.globalAlpha *= 0.7; dot(32, 56, 4, "#ff9d7a"); dot(68, 56, 4, "#ff9d7a"); g.globalAlpha /= 0.7;
      g.fillStyle = INK; g.beginPath();
      if (talk > 0.05) { g.ellipse(50, 59, 5.5, 1.5 + talk * 5, 0, 0, TAU); g.fill(); g.fillStyle = "#e2604f"; g.beginPath(); g.ellipse(50, 60 + talk * 3, 3, talk * 2.2, 0, 0, TAU); g.fill(); }
      else if (mood === "think") { g.arc(50, 60, 2.8, 0, TAU); g.fill(); } else { g.moveTo(42, 56); g.quadraticCurveTo(50, 67, 58, 56); g.closePath(); g.fill(); }
      at(66, 15, () => { for (let i = 0; i < 6; i++) dot(Math.cos(i * TAU / 6) * 4.6, Math.sin(i * TAU / 6) * 4.6, 3.6, ORANGE); dot(0, 0, 3.2, "#b04e28"); g.fillStyle = "#3e8e41"; g.beginPath(); g.ellipse(9, -5, 4.5, 2.4, -0.5, 0, TAU); g.fill(); });
    }, { r, s: size / 100, sx: 1 + squash, sy: 1 - squash, a });
  }
  /** The child, facing us. The back of the phone is what we see. lx, ly: where the eyes look, -1 to 1. */
  function child(x, y, s, t, { sad = 0, smile = 0, lx = 0, ly = 0.8, phone = 1, phoneY = 0, light = 0.5, rgb = "120,190,255", tear = 0, wow = 0 } = {}) {
    at(x, y, () => {
      const breathe = Math.sin(t * 1.7) * 4;
      g.fillStyle = PINK; g.beginPath(); g.moveTo(-250, 430); g.quadraticCurveTo(-240, 150, -90, 128 + breathe); g.lineTo(90, 128 + breathe); g.quadraticCurveTo(240, 150, 250, 430); g.fill(); g.save(); g.clip();
      for (let i = 0; i < 4; i++) { g.strokeStyle = "rgba(255,255,255,.16)"; g.lineWidth = 14; g.beginPath(); g.moveTo(-235, 220 + i * 60); g.quadraticCurveTo(0, 260 + i * 60, 235, 220 + i * 60); g.stroke(); } g.restore();
      box(-42, 70, 84, 90, 30, "#a86a42");
      at(0, breathe * 0.6 + sad * 10, () => {
        for (const e of [-1, 1]) { dot(e * 152, 0, 30, "#b5764b"); dot(e * 152, 2, 16, "#9a5f3a"); }
        g.fillStyle = "#24140f"; g.beginPath(); g.ellipse(0, -42, 166, 150, 0, 0, TAU); g.fill();
        g.fillStyle = "#c08154"; g.beginPath(); g.ellipse(0, 8, 146, 134, 0, 0, TAU); g.fill();
        g.fillStyle = "#24140f"; g.beginPath(); g.moveTo(-146, -10); g.quadraticCurveTo(-130, -170, 10, -168); g.quadraticCurveTo(140, -160, 147, -8); g.quadraticCurveTo(120, -70, 70, -84); g.quadraticCurveTo(50, -56, 10, -86); g.quadraticCurveTo(-30, -52, -62, -84); g.quadraticCurveTo(-120, -66, -146, -10); g.fill();
        g.strokeStyle = "#24140f"; g.lineWidth = 11; g.lineCap = "round"; for (const [a, b, c, d] of [[10, -180, 34, -222], [-8, -182, -24, -214]]) { g.beginPath(); g.moveTo(a, b); g.quadraticCurveTo(a + (c - a) * 0.2, d, c, d); g.stroke(); }
        const blink = t % 3.7 < 0.12 ? 0.08 : 1;
        for (const e of [-1, 1]) {
          g.fillStyle = "#fff"; g.beginPath(); g.ellipse(e * 58, 6, 32, 34 * blink * (1 + wow * 0.12), 0, 0, TAU); g.fill();
          if (blink === 1) { dot(e * 58 + lx * 11, 6 + ly * 12, 19, "#2a1710"); dot(e * 58 + lx * 11 + 6, ly * 12 - 1, 6.5, "#fff"); if (phone && light > 0.3) { g.fillStyle = `rgba(${rgb},.75)`; g.fillRect(e * 58 + lx * 11 - 10, 12 + ly * 12, 10, 7); } }
          g.strokeStyle = "#24140f"; g.lineWidth = 9; g.beginPath(); g.moveTo(e * 88, -46 - wow * 12 + sad * 12); g.quadraticCurveTo(e * 58, -62 - wow * 16 + sad * 4, e * 32, -48 - wow * 14 - sad * 16); g.stroke();
          g.fillStyle = "rgba(226,96,79,.3)"; g.beginPath(); g.ellipse(e * 92, 56, 26, 16, 0, 0, TAU); g.fill();
          if (tear > 0) for (let i = 0; i < 2; i++) { const k = (t * 0.55 + i * 0.5 + (e > 0 ? 0.25 : 0)) % 1; g.globalAlpha = tear * Math.sin(k * Math.PI); g.fillStyle = "#a9dcff"; g.beginPath(); const ty = 40 + k * 90; g.moveTo(e * 66, ty - 16); g.quadraticCurveTo(e * 66 + 12, ty + 4, e * 66, ty + 9); g.quadraticCurveTo(e * 66 - 12, ty + 4, e * 66, ty - 16); g.fill(); g.globalAlpha = 1; }
        }
        g.strokeStyle = "#9a5f3a"; g.lineWidth = 6; g.beginPath(); g.arc(0, 40, 9, 0.3, 2.8); g.stroke();
        g.strokeStyle = "#5a2a1c"; g.lineWidth = 8;
        if (wow > 0.4) { g.fillStyle = "#5a2a1c"; g.beginPath(); g.ellipse(0, 88, 14, 17 * wow, 0, 0, TAU); g.fill(); }
        else if (smile > 0.5) { g.fillStyle = "#5a2a1c"; g.beginPath(); g.moveTo(-42, 76); g.quadraticCurveTo(0, 76 + 62 * smile, 42, 76); g.closePath(); g.fill(); g.fillStyle = "#fff"; g.fillRect(-28, 77, 56, 9); }
        else { g.beginPath(); g.moveTo(-28, 88 + sad * 8 - smile * 6); g.quadraticCurveTo(0, 88 - sad * 20 + smile * 26, 28, 88 + sad * 8 - smile * 6); g.stroke(); }
      });
      if (phone > 0) {
        glow(0, 60 + phoneY, 330, rgb, light * phone * 0.55);
        at(0, 262 + phoneY, () => { box(-92, -98, 184, 340, 30, "#2b1a10"); box(-92, -98, 184, 340, 30, null, `rgba(${rgb},${0.5 + light * 0.5})`, 5); dot(-56, -62, 15, "#4b3425"); dot(-56, -22, 15, "#4b3425"); }, { a: phone });
      }
      for (const e of [-1, 1]) at(e * 98, 330, () => { g.fillStyle = "#b5764b"; box(-40, -46, 80, 110, 38, "#b5764b"); for (let i = 0; i < 3; i++) box(e < 0 ? 8 : -60, -40 + i * 30, 52, 24, 12, "#c08154"); });
    }, { s });
  }
  function phoneFrame(x, y, h, paint, { r = 0, skew = 0, ratio = 488 / 928, a = 1 } = {}) {
    const w = h * ratio;
    at(x, y, () => {
      g.transform(1, skew, 0, 1, 0, 0);
      shadow(() => box(-w / 2 - 17, -h / 2 - 17, w + 34, h + 34, 74, "#2b1a10"), 80, 40);
      box(-w / 2 - 17, -h / 2 - 17, w + 34, h + 34, 74, null, "rgba(255,255,255,.16)", 3);
      g.save(); g.beginPath(); g.roundRect(-w / 2, -h / 2, w, h, 58); g.clip(); paint(-w / 2, -h / 2, w, h); g.restore();
    }, { r, a });
  }
  function kolam(x, y, s, k, t, { ink = "#b04e28", a = 1 } = {}) {
    at(x, y, () => { for (let i = 0; i < 24; i++) { const ring = Math.floor(i / 8), [p, q, w] = [[10, 40, 15], [34, 66, 17], [60, 94, 20]][ring], on = back(clamp(k * 24 - i)); if (on <= 0) continue; at(0, 0, () => { g.beginPath(); g.moveTo(0, -p); g.quadraticCurveTo(w * on, -(p + q) / 2, 0, -mix(p, q, on)); g.quadraticCurveTo(-w * on, -(p + q) / 2, 0, -p); g.fillStyle = i % 2 ? SUN : "#ffe08a"; g.fill(); g.strokeStyle = ink; g.lineWidth = 2.6; g.stroke(); }, { r: ((i % 8) * 45 + (ring % 2) * 22.5) * TAU / 360 }); } dot(0, 0, 6 * clamp(k * 8), ink); }, { s: s / 100, r: t * 0.06, a });
  }
  const starShape = (x, y, r, fill, turn = 0) => { g.beginPath(); for (let i = 0; i < 10; i++) { const q = i * TAU / 10 - TAU / 4 + turn, d = i % 2 ? r * 0.5 : r; g.lineTo(x + Math.cos(q) * d, y + Math.sin(q) * d); } g.closePath(); g.fillStyle = fill; g.lineJoin = "round"; g.strokeStyle = fill; g.lineWidth = r * 0.25; g.stroke(); g.fill(); };
  function burst(x, y, t, n = 46, power = 900, seed = 0) {
    if (t < 0 || t > 2.6) return;
    for (let i = 0; i < n; i++) { const q = rnd(i + seed) * TAU, v = power * (0.35 + rnd(i + 50 + seed) * 0.65), d = (1 - Math.exp(-2.4 * t)) / 2.4, px = x + Math.cos(q) * v * d, py = y + Math.sin(q) * v * d + 260 * t * t; at(px, py, () => (i % 3 ? box(-9, -6, 18, 12, 3, PAPER[i % 5]) : starShape(0, 0, 13, SUN)), { r: t * (4 + rnd(i) * 6), a: 2.6 - t }); }
  }

  // ---- backgrounds
  function night(t, warm = 0) {
    const q = g.createLinearGradient(0, 0, 0, H); q.addColorStop(0, "#0b1030"); q.addColorStop(1, "#2a1b4d"); g.fillStyle = q; g.fillRect(0, 0, W, H);
    if (warm) { const p = g.createLinearGradient(0, 0, 0, H); p.addColorStop(0, `rgba(60,30,90,${warm})`); p.addColorStop(1, `rgba(240,140,70,${warm * 0.8})`); g.fillStyle = p; g.fillRect(0, 0, W, H); }
    for (let i = 0; i < 70; i++) { g.globalAlpha = 0.3 + 0.5 * Math.abs(Math.sin(t * (0.5 + rnd(i)) + i)); dot(rnd(i + 9) * W, rnd(i + 99) * 620, 1 + rnd(i + 5) * 2.2, "#fff"); } g.globalAlpha = 1;
    glow(1580, 200, 340, "255,240,200", 0.28); g.fillStyle = "#fff3cf"; g.beginPath(); g.arc(1580, 200, 74, -2.2, 1.5); g.quadraticCurveTo(1640, 190, 1580 + Math.cos(-2.2) * 74, 200 + Math.sin(-2.2) * 74); g.fill();
  }
  function warm(t, top = "#fdf3e4", low = "#f6dfc2", ray = "255,197,49") {
    const q = g.createLinearGradient(0, 0, 0, H); q.addColorStop(0, top); q.addColorStop(1, low); g.fillStyle = q; g.fillRect(0, 0, W, H);
    at(W / 2, H / 2, () => { for (let i = 0; i < 16; i++) { g.fillStyle = `rgba(${ray},.13)`; g.beginPath(); g.moveTo(0, 0); g.arc(0, 0, 1300, i * TAU / 16, i * TAU / 16 + TAU / 32); g.fill(); } }, { r: t * 0.05 });
    for (let i = 0; i < 16; i++) { const x = ((rnd(i) * W + t * (12 + rnd(i + 3) * 22)) % (W + 120)) - 60, y = rnd(i + 20) * H + Math.sin(t * 0.8 + i) * 26; g.globalAlpha = 0.5; i % 3 === 0 ? starShape(x, y, 13, SUN, t * 0.5 + i) : i % 3 === 1 ? dot(x, y, 9, PAPER[i % 5]) : at(x, y, () => { g.strokeStyle = PAPER[i % 5]; g.lineWidth = 6; g.beginPath(); g.arc(0, 0, 13, 0, Math.PI); g.stroke(); }, { r: t + i }); g.globalAlpha = 1; }
  }
  /** Pops each word up, one after another. */
  function pop(words, x, y, size, t, { c = INK, gap = 0.09, al = "center" } = {}) {
    g.font = `800 ${size}px Baloo`; const list = words.split(" "), sp = size * 0.26, wide = list.map((w) => g.measureText(w).width), all = wide.reduce((a, b) => a + b, 0) + sp * (list.length - 1); let px = al === "center" ? x - all / 2 : x;
    list.forEach((w, i) => { const k = spring(step(t, i * gap, 0.7)); at(px + wide[i] / 2, y + (1 - k) * 50, () => text(w, 0, 0, size, { c }), { s: Math.max(0.01, k), a: step(t, i * gap, 0.15) }); px += wide[i] + sp; });
  }

  // ---- video cards that never stop scrolling
  const CARD = ["#e5507d", "#4b7bec", "#f7a531", "#8854d0", "#20bf9a", "#eb5a46"];
  function cards(t, speed, a) {
    for (const [x, dir, lane] of [[300, 1, 0], [610, 1, 1], [1310, 1, 2], [1620, 1, 3]]) for (let i = 0; i < 7; i++) {
      const y = ((((i * 260 + lane * 120 - speed * dir) % 1820) + 1820) % 1820) - 370, c = CARD[(i * 5 + lane * 2) % 6];
      at(x, y, () => { shadow(() => box(-130, -100, 260, 200, 24, c), 30, 10, "rgba(0,0,0,.4)"); dot(rnd(i + lane) * 120 - 60, -20, 34, "rgba(255,255,255,.35)"); g.fillStyle = "rgba(0,0,0,.25)"; g.beginPath(); g.roundRect(-130, 40, 260, 60, [0, 0, 24, 24]); g.fill(); g.fillStyle = "#fff"; g.beginPath(); g.moveTo(-16, -40); g.lineTo(24, -16); g.lineTo(-16, 8); g.fill(); box(-110, 58, 150 + rnd(i) * 50, 12, 6, "rgba(255,255,255,.8)"); }, { a: a * 0.85, r: Math.sin(t + i + lane) * 0.03, s: 0.95 });
    }
  }
  const bubble = (s, x, y, k, size = 54, tail = 1) => at(x, y, () => { g.font = `800 ${size}px Baloo`; const w = g.measureText(s).width + 70; shadow(() => { box(-w / 2, -58, w, 100, 46, "#fff"); g.fillStyle = "#fff"; g.beginPath(); g.moveTo(tail * -10, 34); g.lineTo(tail * -46, 78); g.lineTo(tail * 34, 36); g.fill(); }, 24, 8); text(s, 0, 14, size); }, { s: Math.max(0.01, spring(k)), a: step(k, 0, 0.1) });
  const footage = (p) => (x, y, w, h) => { const b = assets.film(p); if (b) g.drawImage(b, 1123, 43, 488, 928, x, y, w, h); };
  const talkAt = (time) => (plan.taraTalk.some(([a, b]) => time >= a && time < b) ? Math.abs(Math.sin(time * 13)) * 0.6 + Math.abs(Math.sin(time * 7.3)) * 0.4 : 0);

  const draw = {
    evening(t) { night(t); cards(t, t * 170, step(t, 0.3, 1)); const z = 1 + t * 0.012; at(W / 2, 560, () => child(0, 0, 1.12, t, { light: 0.8 + Math.sin(t * 9) * 0.08, rgb: t % 1.4 < 0.7 ? "120,190,255" : "220,140,255", lx: Math.sin(t * 2) * 0.3 }), { s: z }); },
    more(t, s) { night(t + 4); const u = s.off + t; cards(u, s.off * 170 + t * 170 + t * t * 260, 1); at(W / 2, 560, () => child(0, 0, 1.12, u, { light: 0.95, rgb: t % 0.8 < 0.4 ? "255,150,200" : "120,220,255", lx: Math.sin(t * 5) * 0.3, smile: 0.2 }), { s: 1.05 + t * 0.02 }); bubble("One more!", 640, 260, step(t, 0.25, 0.8), 58, -1); bubble("Just one more!", 1300, 330, step(t, 1.7, 0.8), 62, 1); },
    tears(t) {
      night(t + 8); const up = smooth(step(t, 0.35, 1.1)); cards(t, 1400 + ease(step(t, 0, 0.6)) * 200, 1 - step(t, 0.3, 0.7));
      const sad = smooth(step(t, 0.9, 0.7)), y = -up * 1100;
      at(W / 2, 560, () => child(0, 0, 1.12, t, { sad, light: 0.8 * (1 - up), phoneY: y, ly: mix(0.8, up < 1 ? -1 : 0.6, step(t, 0.35, 0.4)), tear: step(t, 1.5, 0.6) }), { s: 1.12 });
      if (up < 1 && t > 0.1) at(W / 2 + 60, 740 + y * 1.25, () => { g.fillStyle = "#7a5bb5"; box(-10, -1100, 150, 1000, 40, "#5e4a9c"); box(-4, -120, 138, 150, 60, "#c08154"); for (let i = 0; i < 4; i++) box(-50, -90 + i * 34, 100, 30, 15, "#b5764b"); }, { a: step(t, 0.1, 0.25) });
      g.fillStyle = `rgba(10,14,50,${0.32 * sad})`; g.fillRect(0, 0, W, H);
    },
    whatif(t, s) {
      night(t + 12); const land = s.len - 0.55, k = smooth(step(t, 0.5, land - 0.5)), q = k * TAU * 1.6, r = (1 - k) * 560, sx = W / 2 + Math.sin(q) * r, sy = mix(60, 790, k) - Math.sin(k * Math.PI) * 60;
      at(W / 2, 560, () => child(0, 0, 1.12, t + 5, { phone: 0, sad: 1 - step(t, 1, 1.2), wow: smooth(step(t, 2.2, 0.8)), tear: 1 - step(t, 0.2, 0.8), lx: clamp((sx - W / 2) / 300, -1, 1), ly: clamp((sy - 560) / 260, -1, 1) }), { s: 1.12 });
      g.fillStyle = `rgba(10,14,50,${0.32 * (1 - k)})`; g.fillRect(0, 0, W, H);
      for (let i = 26; i >= 0; i--) { const kk = smooth(step(t - i * 0.028, 0.5, land - 0.5)), qq = kk * TAU * 1.6, rr = (1 - kk) * 560; g.globalAlpha = (1 - i / 27) * 0.5 * step(t, 0.4, 0.4); dot(W / 2 + Math.sin(qq) * rr + (rnd(i) - 0.5) * i, mix(60, 790, kk) - Math.sin(kk * Math.PI) * 60 + (rnd(i + 7) - 0.5) * i, 13 - i * 0.42, SUN); } g.globalAlpha = 1;
      glow(sx, sy, 330, "255,205,90", 0.75 * step(t, 0.4, 0.5)); starShape(sx, sy, 24 + Math.sin(t * 8) * 4, "#fff3c4", t * 2);
      const f = step(t, land, 0.55); if (f) { g.fillStyle = "#fdf3e4"; g.beginPath(); g.arc(sx, sy, ease(f) * 1400, 0, TAU); g.fill(); }
    },
    tara(t) {
      warm(t); kolam(W / 2, 400, 470, step(t, 0.1, 2.2), t, { a: 0.55 });
      const k = spring(step(t, 0.1, 1)), hop = Math.abs(Math.sin(t * 3.4)) * 34 * step(t, 1, 0.4); burst(W / 2, 400, t - 0.25, 60, 1500);
      tara(W / 2, 400 - hop, 400 * Math.max(0.01, k), t, { mood: t > 2.4 ? "joy" : "happy", r: Math.sin(t * 2.2) * 0.08, squash: hop < 6 && t > 1 ? 0.05 : 0 });
      "NaMoBo".split("").forEach((c, i) => { const q = spring(step(t, 1.75 + i * 0.08, 0.8)); at(W / 2 + [-275, -170, -45, 85, 190, 290][i], 850 - Math.max(0, Math.sin(t * 4 - i * 0.6)) * 12 * step(t, 2.6, 0.3), () => text(c, 0, 0, 200, { c: [PINK, "#0e8c87", ORANGE][i >> 1] }), { s: Math.max(0.01, q), a: step(t, 1.75 + i * 0.08, 0.1) }); });
    },
    watch(t, s) {
      warm(t, "#d9f1ee", "#a8dcd5", "255,255,255"); const e = ease(step(t, 0, 0.8)), stop = s.stop, still = step(t, stop, 0.25);
      phoneFrame(1240, mix(1500, 530, e) + Math.sin(t * 1.3) * 10 * (1 - still), 880, footage(t), { r: Math.sin(t * 0.9) * 0.025 * (1 - still) + 0.03, skew: -0.02 });
      if (t < stop) { pop("A cartoon, as usual.", 500, 400, 92, t - 0.4, { c: TEAL }); for (let i = 0; i < 5; i++) { const k = (t * 0.4 + i / 5) % 1; g.globalAlpha = Math.sin(k * Math.PI) * step(t, 0.8, 0.5); text("♪", 780 + Math.sin(k * 6 + i) * 60 - i * 60, 760 - k * 300, 70, { c: PAPER[i] }); g.globalAlpha = 1; } }
      else { const u = t - stop; for (let i = 0; i < 3; i++) { const k = (u * 0.7 + i / 3) % 1; g.strokeStyle = `rgba(255,138,31,${(1 - k) * 0.5})`; g.lineWidth = 12; g.beginPath(); g.arc(560, 440, 130 + k * 260, 0, TAU); g.stroke(); } at(560, 440, () => { dot(0, 0, 130, ORANGE); box(-48, -55, 34, 110, 12, "#fff"); box(14, -55, 34, 110, 12, "#fff"); }, { s: spring(step(u, 0, 0.8)) }); pop("Gently paused.", 560, 760, 92, u - 0.3, { c: TEAL }); }
    },
    question(t, s, time) {
      warm(t + 7, "#fff1c9", "#ffd98a", "255,255,255"); const wrong = t > s.wrong && t < s.right, won = t > s.right, u = t - s.right;
      phoneFrame(1300, 530, 880, footage(t), { r: 0.03 - smooth(step(t, 0, 1)) * 0.03 + (wrong ? Math.sin((t - s.wrong) * 38) * 0.02 * Math.exp(-(t - s.wrong) * 6) : 0) });
      const hop = won ? Math.abs(Math.sin(u * 5)) * 90 * Math.exp(-u * 0.5) : 0, talk = talkAt(time);
      if (t < s.wrong) for (let i = 0; i < 3; i++) at(300 + i * 250, 240 + Math.sin(t * 2 + i) * 22, () => text("?", 0, 0, 130, { c: PAPER[i + 1] }), { r: Math.sin(t * 1.6 + i) * 0.2, s: Math.max(0.01, spring(step(t, 0.3 + i * 0.2, 0.8))) });
      tara(560, 540 - hop + Math.sin(t * 2.2) * 8, 480 * spring(step(t, 0, 0.9)), t, { mood: won ? "joy" : wrong ? "think" : "happy", talk, r: won ? Math.sin(u * 5) * 0.16 : wrong ? -0.1 : Math.sin(t * 1.4) * 0.05, look: won ? 0 : 1.6 });
      if (wrong) pop("Almost! Try again.", 560, 905 - 60, 84, t - s.wrong - 0.5, { c: "#a8480f" }); if (won) pop("You did it!", 560, 880, 120, u - 0.1, { c: PINK });
      burst(560, 480, u, 70, 1700, 9); burst(1300, 420, u - 0.25, 50, 1300, 40);
    },
    stars(t) {
      warm(t + 20, "#fff1c9", "#ffd98a", "255,255,255"); phoneFrame(1300, 530, 880, footage(t));
      kolam(560, 480, 350, 0.35 + step(t, 0.1, 2.2) * 0.65, t); for (let i = 0; i < 14; i++) { const k = step(t, i * 0.13, 0.9); if (k <= 0 || k >= 1) continue; const e = smooth(k); starShape(mix(1240, 560, e), mix(620, 480, e) - Math.sin(k * Math.PI) * (220 + rnd(i) * 200), 26, i % 2 ? SUN : ORANGE, t * 6 + i); }
      tara(560, 480, 190 + Math.sin(t * 6) * 8, t, { mood: "joy" });
    },
    blocked(t) {
      warm(t, "#e8def6", "#cdbbe9", "255,255,255"); phoneFrame(mix(1300, 1240, ease(step(t, 0, 0.6))), 530, 880, footage(t), { r: 0.02 });
      const k = (t * 0.62) % 1, x = k < 0.5 ? mix(60, 380, ease(k * 2)) : mix(380, 60, smooth(k * 2 - 1)); at(x, 470, () => { box(-70, -70, 140, 140, 36, "#6b4c35"); text("₹", 0, 32, 90, { c: "#fff", f: "Mukta", w: 600 }); }, { r: (k - 0.5) * 0.7 });
      const hit = Math.exp(-Math.abs(k - 0.5) * 16); g.strokeStyle = `rgba(14,140,135,${0.45 + hit * 0.5})`; g.lineWidth = 16 + hit * 12; g.beginPath(); g.arc(690, 470, 230 + hit * 10, 0, TAU); g.stroke(); dot(690, 470, 216, "rgba(255,255,255,.5)");
      tara(690, 470, 300, t, { r: Math.sin(t * 4.5) * 0.1 }); pop("Not this one, friend.", 520, 850, 78, t - 0.5, { c: "#4b3277" });
    },
    phone(t, s) {
      warm(t, "#0f7d75", "#07544f", "255,255,255"); const e = ease(step(t, 0, 0.9)), b = s.back - s.start, br = s.brk - s.start;
      const app = ["▶", "♫", "★", "✎", "☺", "◆"]; for (let i = 0; i < 6; i++) { const q = i * TAU / 6 + t * 0.35, x = W / 2 + Math.cos(q) * 660, y = 520 + Math.sin(q) * 330, hush = t > br && t < b ? 0.35 : 1; at(x, y, () => { shadow(() => box(-62, -62, 124, 124, 34, CARD[i]), 24, 10); text(app[i], 0, 28, 76, { c: "#fff", f: "Segoe UI Symbol, sans-serif", w: 400 }); }, { s: spring(step(t, 0.5 + i * 0.12, 0.8)) * mix(0.8, 1, hush), a: hush, r: Math.sin(t * 2 + i) * 0.08 }); }
      phoneFrame(W / 2, mix(1600, 540, e) + Math.sin(t * 1.2) * 6, 930, (x, y, w, h) => { const v = assets.phone(t); if (v) g.drawImage(v, x, y, w, h); }, { ratio: 1080 / 2340, r: (1 - e) * 0.3 + Math.sin(t * 0.8) * 0.012 });
      if (t > br) { const u = t - br, out = 1 - step(t, b + 0.4, 0.5); tara(430, 560 + Math.sin(t * 2.4) * 12, 300 * spring(step(u, 0, 0.9)) * Math.max(0.01, out), t, { talk: talkAt(plan.scenes.find((q) => q.name === "phone").at + t), mood: t > s.win - s.start ? "joy" : "happy", look: 1.6 }); }
      burst(W / 2, 460, t - (s.win - s.start), 80, 1700, 77);
      at(1500, 210, () => { g.font = "600 34px Mukta"; box(-215, -40, 430, 66, 33, "rgba(255,248,234,.16)"); text("Recorded on a real phone", 0, 6, 34, { f: "Mukta", w: 600, c: "#fff8ea" }); }, { a: step(t, 1, 0.5) });
    },
    /** A drawn example: the child says the answer and Tara cheers. The screen copies the app's own. */
    speak(t, s, time) {
      warm(t + 11, "#fde3ec", "#f6bfd3", "255,255,255"); const won = t > s.win, u = t - s.win, on = t > s.said && t < s.said + s.childLen, e = ease(step(t, 0, 0.9));
      child(mix(-300, 430, e), 680, 0.98, t, { lx: 0.75, ly: 0.15, phone: 0, light: 0, smile: won ? 1 : 0.45, wow: on ? 0.45 + Math.abs(Math.sin((t - s.said) * 9)) * 0.55 : 0 });
      if (t > s.said) bubble("Foxes!", 640, 330, step(t, s.said, 0.7) * (1 - step(t, s.win + 0.5, 0.3)), 72, 1);
      for (let i = 0; i < 4; i++) { const k = (t - s.said - i * 0.16) / 0.8; if (k <= 0 || k >= 1) continue; g.strokeStyle = `rgba(194,65,122,${Math.sin(k * Math.PI) * 0.7})`; g.lineWidth = 11; g.lineCap = "round"; g.beginPath(); g.arc(560, 740, 70 + k * 270, -0.42, 0.42); g.stroke(); }
      phoneFrame(1120, mix(1600, 490, e), 860, (x, y, w, h) => {
        const cx = x + w / 2; g.fillStyle = "#fbf3e6"; g.fillRect(x, y, w, h);
        if (won) {
          kolam(cx, y + 300, 170, step(u, 0, 1.4), t); tara(cx, y + 300 - Math.abs(Math.sin(u * 5)) * 26, 170 * Math.max(0.01, spring(step(u, 0, 0.8))), t, { mood: "joy", talk: talkAt(time) });
          text("You got it right!", cx, y + 560, 50, { c: TEAL }); text("Wow, you are", cx, y + 625, 50); text("amazing!", cx, y + 685, 50);
          for (let i = 0; i < 3; i++) starShape(cx + (i - 1) * 84, y + 765, 26 * Math.max(0.01, spring(step(u, 0.4 + i * 0.16, 0.7))), SUN); return;
        }
        box(x + 26, y + 40, 150, 50, 25, "#fff", "#e6d3b8", 3); text("English", x + 101, y + 75, 28);
        box(x + 26, y + 112, w - 52, 190, 30, "#fff", "#e6d3b8", 3); text("What is the plural", cx, y + 196, 42); text("of ‘Fox’?", cx, y + 250, 42);
        const live = t > s.tap && t < s.heard, press = Math.sin(clamp((t - s.tap + 0.12) / 0.24) * Math.PI) * 0.06;
        at(cx, y + 358, () => {
          if (t >= s.heard) { text("I heard: Foxes", 0, 14, 44, { c: TEAL }); return; }
          box(-w / 2 + 26, -38, w - 52, 76, 38, live ? "#fbdccb" : "#ffeec0", live ? "#c8552b" : INK, 3); const c = live ? "#c8552b" : TEAL, p = live ? 1 + Math.abs(Math.sin(t * 6)) * 0.25 : 1;
          at(-w / 2 + 74, 0, () => { box(-8, -22, 16, 28, 8, c); g.strokeStyle = c; g.lineWidth = 4; g.beginPath(); g.arc(0, -4, 14, 0, Math.PI); g.stroke(); g.beginPath(); g.moveTo(0, 10); g.lineTo(0, 20); g.stroke(); }, { s: p });
          text(live ? "I’m listening…" : "Say your answer", 22, 13, 36);
        }, { s: 1 - press });
        ["Trees", "Bags", "Foxes", "Schools"].forEach((o, i) => { box(x + 26, y + 424 + i * 104, w - 52, 86, 24, "#fff", "#d9c4a6", 3); text(o, cx, y + 480 + i * 104, 38); });
      }, { r: (1 - e) * 0.2 });
      tara(1640, 430 + Math.sin(t * 2.4) * 12, 300 * Math.max(0.01, spring(step(t, 0.7, 0.9))), t, { talk: talkAt(time), mood: won ? "joy" : "happy", look: -1.6, r: won ? Math.sin(u * 5) * 0.14 : Math.sin(t * 1.4) * 0.05 });
      at(1640, 710, () => { shadow(() => box(-255, -74, 510, 138, 40, "#fffaf1"), 24, 10); text("Understood on the phone.", 0, -14, 38, { f: "Mukta", w: 600 }); text("The sound is never saved.", 0, 38, 38, { f: "Mukta", w: 600 }); }, { s: Math.max(0.01, spring(step(t, s.tap + 0.3, 0.8))), a: step(t, s.tap + 0.3, 0.2) });
      text("A drawn example", 1640, 850, 32, { f: "Mukta", w: 600, c: "#7a3d57" }); burst(1120, 400, u, 70, 1500, 123);
    },
    parent(t) {
      warm(t, "#fdf3e4", "#f3d9b8"); const e = spring(step(t, 0, 1));
      at(W / 2, mix(700, 500, e), () => {
        shadow(() => box(-760, -390, 1520, 780, 48, "#fffaf1")); text("⭐", -670, -272, 74, { al: "left", f: "Segoe UI Emoji", w: 400 }); text("Asha", -570, -278, 76, { al: "left" });
        const n = Math.round(mix(0, 134, ease(step(t, 0.4, 1.6)))); box(470, -344, 210, 82, 41, SUN, INK, 4); text(`★ ${n}`, 575, -286, 52);
        kolam(-560, -40, 170, step(t, 0.4, 2) * 0.5, t); pop("EVS is going best.", -360, -70, 74, t - 0.9, { al: "left" }); pop("Maths needs a little help.", -360, 20, 74, t - 1.7, { al: "left", c: "#0e8c87" });
        [["Maths", 0.5, ORANGE], ["English", 0.8, "#0e8c87"], ["EVS", 0.9, PINK]].forEach(([l, v, c], i) => { const y = 118 + i * 84, k = ease(step(t, 1.5 + i * 0.3, 1.1)); text(l, -690, y + 18, 48, { al: "left", f: "Mukta", w: 600 }); box(-470, y - 18, 1150, 40, 20, "#efdfc9"); box(-470, y - 18, Math.max(40, 1150 * v * k), 40, 20, c); });
        text("Sample week, from the demo family", 0, 366, 30, { f: "Mukta", w: 600, c: "#7a5c45" });
      }, { s: mix(0.7, 1, e), a: step(t, 0, 0.25) });
      tara(1660, 800, 230 * spring(step(t, 1, 0.9)), t, { mood: "joy", r: Math.sin(t * 3) * 0.1 });
    },
    plan(t) {
      warm(t + 5, "#e3f3df", "#bfe0b8", "255,255,255"); const chips = ["Class", "Age", "Answers", "App time"], go = smooth(step(t, 2.7, 0.9));
      chips.forEach((c, i) => { const q = i * TAU / 4 + t * 0.6, r = 330 * (1 - go); at(W / 2 + Math.cos(q) * r * 1.7, 430 + Math.sin(q) * r * 0.8, () => { shadow(() => box(-150, -52, 300, 104, 52, PAPER[(i + 1) % 5]), 24, 10); text(c, 0, 18, 54, { c: "#fff" }); }, { s: Math.max(0.01, spring(step(t, 0.15 + i * 0.2, 0.8)) * (1 - go)), a: 1 - go }); });
      tara(W / 2, mix(430, 165, go), mix(300, 190, go), t, { mood: go < 0.5 ? "think" : "joy", r: Math.sin(t * 3) * 0.08 });
      const k = spring(step(t, 3.1, 1)); if (t > 3.1) at(W / 2, 560, () => {
        shadow(() => box(-740, -300, 1480, 620, 48, "#fffaf1")); text("This week’s question plan", 0, -205, 68);
        let x = -660; for (const [l, v, c] of [["Maths", 42, ORANGE], ["English", 32, "#0e8c87"], ["EVS", 26, PINK]]) { const w = (1320 - 24) * v / 100 * ease(step(t, 3.5, 1)); if (w > 40) { box(x, -160, w, 110, 26, c); if (w > 230) text(`${l} ${v}%`, x + w / 2, -86, 52, { c: "#fff" }); } x += w + 12; }
        ["Adding", "Taking away", "Number patterns"].forEach((c, i) => at(-430 + i * 430, 20, () => { box(-190, -40, 380, 78, 39, "#fff0c4", SUN, 4); text(c, 0, 14, 44, { f: "Mukta", w: 600 }); }, { s: Math.max(0.01, spring(step(t, 4.2 + i * 0.18, 0.7))) }));
        g.globalAlpha *= step(t, 4.9, 0.5); text("“…maths needs a little extra practice, so we are giving more", 0, 140, 44, { f: "Mukta", w: 400 }); text("maths questions at an easier level to build confidence.”", 0, 198, 44, { f: "Mukta", w: 400 }); text("From a real plan, written by Mastra for a demo child", 0, 272, 32, { f: "Mukta", w: 600, c: "#7a5c45" });
      }, { s: mix(0.7, 1, k), a: step(t, 3.1, 0.2) });
    },
    tech(t, s) {
      warm(t, "#103f5c", "#0a2740", "120,200,255"); const P = [[W / 2, 330], [430, 640], [1490, 640]], on = s.cues;
      const line = (a, b, k, c) => { g.strokeStyle = "rgba(255,255,255,.22)"; g.lineWidth = 8; g.setLineDash([4, 22]); g.lineCap = "round"; g.beginPath(); g.moveTo(...a); g.lineTo(mix(a[0], b[0], k), mix(a[1], b[1], k)); g.stroke(); g.setLineDash([]); if (k === 1) for (let i = 0; i < 4; i++) { const q = (t * 0.5 + i / 4) % 1; glow(mix(a[0], b[0], q), mix(a[1], b[1], q), 40, c, 0.8); dot(mix(a[0], b[0], q), mix(a[1], b[1], q), 9, "#fff"); } };
      line(P[0], P[1], ease(step(t, on[1], 0.6)), "169,220,242"); line(P[0], P[2], ease(step(t, on[2], 0.6)), "255,185,174");
      [["Convex", "answers and stars, live", SUN], ["Mastra", "plans, and weekly notes", "#a9dcf2"], ["Sentry", "watches for errors", "#ffb9ae"]].forEach(([n, d, c], i) => { const k = spring(step(t, on[i], 1)); at(P[i][0], P[i][1] + Math.sin(t * 1.5 + i * 2) * 10, () => { glow(0, 0, 380, "255,255,255", 0.12); shadow(() => box(-270, -120, 540, 240, 48, "#fffaf1")); box(-46, -88, 92, 14, 7, c); text(n, 0, 24, 96); text(d, 0, 80, 40, { f: "Mukta", w: 600, c: "#6b4c35" }); }, { s: Math.max(0.01, k), a: step(t, on[i], 0.1) }); });
    },
    end(t) {
      night(t + 30, smooth(step(t, 0.5, 3)) * 0.75); const w = smooth(step(t, 1.8, 1.6)); cards(t, t * 90, (1 - step(t, 1.6, 1)) * 0.8); kolam(W / 2, 400, 560, step(t, 1.8, 3.2), t, { a: 0.5 });
      for (let i = 0; i < 26; i++) { const k = (t * 0.16 + rnd(i)) % 1; g.globalAlpha = Math.sin(k * Math.PI) * w; starShape(W / 2 + (rnd(i + 4) - 0.5) * 1700 + Math.sin(t + i) * 40, 1050 - k * 1000, 9 + rnd(i + 8) * 14, i % 3 ? SUN : "#fff3c4", t + i); } g.globalAlpha = 1;
      at(W / 2, 580, () => child(0, 0, 1.05, t, { smile: w, light: 0.8, rgb: w > 0.5 ? "255,205,90" : "120,190,255", ly: mix(0.8, 0.1, w), lx: Math.sin(t) * 0.2 }), { s: 1.02 + t * 0.01 });
      tara(1290, mix(-200, 400, back(step(t, 2.2, 1))) + Math.sin(t * 2.4) * 14, 240, t, { mood: t > 4 ? "joy" : "happy", r: Math.sin(t * 2) * 0.1, look: -1.6 });
    },
    last(t) {
      warm(t, "#fff6df", "#ffdf9e"); kolam(W / 2, 330, 400, 1, t, { a: 0.4 }); burst(W / 2, 330, t - 0.3, 70, 1500, 200); tara(W / 2, 320 - Math.abs(Math.sin(t * 3)) * 20, 300 * spring(step(t, 0, 0.9)), t, { mood: "joy", r: Math.sin(t * 2) * 0.07 });
      pop("NaMoBo", W / 2, 640, 190, t - 0.3, { c: TEAL }); pop("Don’t ban the phone. Break up the scrolling.", W / 2, 745, 66, t - 1.2);
      at(W / 2, 850, () => { shadow(() => box(-390, -52, 780, 100, 50, TEAL), 24, 10); text("na-mo-bo-app.vercel.app", 0, 16, 54, { c: "#fff8ea" }); }, { s: Math.max(0.01, spring(step(t, 2.2, 0.9))) });
    },
  };

  const WIPE = { watch: "#0e8c87", question: SUN, blocked: "#8e6fc4", phone: TEAL, speak: PINK, parent: ORANGE, plan: GREEN, tech: "#123f5c", end: "#1a1440", last: SUN };
  function captions(time) {
    const c = plan.captions.find((x) => time >= x.at - 0.1 && time < x.end + 0.35); if (!c) return;
    const a = Math.min(step(time, c.at - 0.1, 0.25), 1 - step(time, c.end + 0.1, 0.25)); g.save(); g.globalAlpha = a; g.font = "600 46px Mukta"; g.textBaseline = "middle"; g.textAlign = "left";
    const sp = 13, w = c.words.map((x) => g.measureText(x.w).width), all = w.reduce((p, q) => p + q, 0) + sp * (w.length - 1); let x = W / 2 - all / 2;
    box(x - 40, 962, all + 80, 78, 39, "rgba(29,17,10,.82)"); c.words.forEach((o, i) => { const k = step(time, o.at, 0.18); g.fillStyle = k > 0 ? (time < o.end ? "#ffd45e" : "#fff") : "rgba(255,255,255,.45)"; g.fillText(o.w, x, 1003 - Math.sin(k * Math.PI) * 6); x += w[i] + sp; }); g.restore();
  }
  return (time) => {
    const s = plan.scenes.findLast((x) => x.at <= time) ?? plan.scenes[0], t = time - s.at; g.save(); draw[s.name](t, s, time); g.restore();
    // A coloured circle closes one scene and opens the next.
    const next = plan.scenes[plan.scenes.indexOf(s) + 1], D = 0.32;
    if (next && WIPE[next.name] && next.at - time < D) { g.fillStyle = WIPE[next.name]; g.beginPath(); g.arc(W / 2, H + 100, smooth(1 - (next.at - time) / D) * 1650, 0, TAU); g.fill(); }
    if (WIPE[s.name] && t < D) { g.fillStyle = WIPE[s.name]; g.beginPath(); g.rect(0, 0, W, H); g.arc(W / 2, H / 2, smooth(t / D) * 1120, 0, TAU, true); g.fill(); }
    captions(time);
    const f = Math.min(1, time / 0.6, (plan.total - time) / 0.8); if (f < 1) { g.fillStyle = `rgba(8,8,24,${1 - Math.max(0, f)})`; g.fillRect(0, 0, W, H); }
  };
};
