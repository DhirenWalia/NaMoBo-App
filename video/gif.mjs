// Makes docs/images/demo.gif from a few moments of out/namobo-demo.mp4. Needs Python with Pillow.
import { createServer } from "node:http"; import { spawnSync } from "node:child_process"; import { mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs"; import { openChrome } from "./cdp.mjs";
const PARTS = [[5, 6.6], [17.2, 19.2], [21.2, 23.4], [28, 29], [30.6, 32], [34, 35], [42.6, 44.6], [47, 48.6], [98.2, 99.8]], FPS = 10;
const f = readFileSync("out/namobo-demo.mp4"), s = createServer((q, r) => { if (q.url === "/") { r.setHeader("Content-Type", "text/html"); return r.end("<canvas width=720 height=405></canvas>"); } r.setHeader("Content-Type", "video/mp4"); r.end(f); }); await new Promise((r) => s.listen(0, "127.0.0.1", r));
rmSync("raw/gif", { recursive: true, force: true }); mkdirSync("raw/gif", { recursive: true });
const c = await openChrome();
try {
  await c.send("Page.enable"); await c.send("Page.navigate", { url: `http://127.0.0.1:${s.address().port}/` }); await new Promise((r) => setTimeout(r, 800));
  const times = PARTS.flatMap(([a, b]) => Array.from({ length: Math.round((b - a) * FPS) }, (_, i) => a + i / FPS));
  const shots = await c.run(`(async()=>{const v=document.createElement('video');v.muted=true;v.src=URL.createObjectURL(await (await fetch('/v.mp4')).blob());await new Promise(r=>v.oncanplaythrough=r);const cv=document.querySelector('canvas'),g=cv.getContext('2d'),o=[];g.imageSmoothingQuality='high';for(const t of ${JSON.stringify(times)}){await new Promise(r=>{v.onseeked=r;v.currentTime=t});g.drawImage(v,0,0,720,405);o.push(cv.toDataURL('image/png'))}return o})()`);
  shots.forEach((d, i) => writeFileSync(`raw/gif/${String(i).padStart(3, "0")}.png`, Buffer.from(d.split(",")[1], "base64")));
} finally { await c.close(); s.close(); }
const py = `from PIL import Image; import glob
f=[Image.open(p).convert("RGB").quantize(96, dither=Image.Dither.NONE) for p in sorted(glob.glob("raw/gif/*.png"))]
f[0].save("../docs/images/demo.gif", save_all=True, append_images=f[1:], duration=${1000 / FPS}, loop=0, optimize=True)`;
const r = spawnSync("python", ["-c", py], { stdio: "inherit" }); if (r.status) process.exit(1);
