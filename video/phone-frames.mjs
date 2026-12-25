// Plays raw/phone.mp4 once and saves the part the video uses as pictures, because jumping around in it is very slow.
import { createServer } from "node:http"; import { mkdirSync, readFileSync, writeFileSync } from "node:fs"; import { openChrome } from "./cdp.mjs";
const f = readFileSync("raw/phone.mp4"), s = createServer((q, r) => { if (q.url === "/") { r.setHeader("Content-Type", "text/html"); return r.end("<canvas width=540 height=1170></canvas>"); } r.setHeader("Content-Type", "video/mp4"); r.end(f); }); await new Promise((r) => s.listen(0, "127.0.0.1", r));
mkdirSync("raw/phone", { recursive: true }); const c = await openChrome(), list = [];
try {
  await c.send("Page.enable"); await c.send("Page.navigate", { url: `http://127.0.0.1:${s.address().port}/` }); await new Promise((r) => setTimeout(r, 800));
  const out = await c.run(`(async()=>{const v=document.createElement('video');v.muted=true;v.src=URL.createObjectURL(await (await fetch('/v.mp4')).blob());await new Promise(r=>v.oncanplaythrough=r);await new Promise(r=>{v.onseeked=r;v.currentTime=26.5});v.playbackRate=.8;const cv=document.querySelector('canvas'),g=cv.getContext('2d'),jobs=[];g.imageSmoothingQuality='high';await new Promise(done=>{const step=(_,m)=>{g.drawImage(v,0,0,540,1170);jobs.push(new Promise(r=>cv.toBlob(b=>{const f=new FileReader();f.onload=()=>r([m.mediaTime,f.result]);f.readAsDataURL(b)},'image/jpeg',.9)));m.mediaTime>42.5?done():v.requestVideoFrameCallback(step)};v.requestVideoFrameCallback(step);v.play()});v.pause();return Promise.all(jobs)})()`);
  out.forEach(([t, d], i) => { const name = String(i).padStart(4, "0") + ".jpg"; writeFileSync("raw/phone/" + name, Buffer.from(d.split(",")[1], "base64")); list.push({ t, f: name }); });
  writeFileSync("raw/phone.json", JSON.stringify(list)); console.log(list.length, "frames", list[0].t, "to", list.at(-1).t, "longest gap", Math.max(...list.slice(1).map((x, i) => x.t - list[i].t)).toFixed(3));
} finally { await c.close(); s.close(); }
