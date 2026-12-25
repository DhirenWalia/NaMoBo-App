// Makes a contact sheet of a video, to check it. Usage: node look.mjs file.mp4 out.jpg from to count
import { createServer } from "node:http"; import { readFileSync, writeFileSync } from "node:fs"; import { openChrome } from "./cdp.mjs";
const [file, out, from, to, n] = process.argv.slice(2); const f = readFileSync(file);
const s = createServer((q, r) => { if (q.url === "/") { r.setHeader("Content-Type", "text/html"); return r.end("<canvas></canvas>"); } r.setHeader("Content-Type", "video/mp4"); r.end(f); }); await new Promise((r) => s.listen(0, "127.0.0.1", r));
const c = await openChrome();
try {
  await c.send("Page.enable"); await c.send("Page.navigate", { url: `http://127.0.0.1:${s.address().port}/` }); await new Promise((r) => setTimeout(r, 800));
  const o = await c.run(`(async()=>{const v=document.createElement('video');v.muted=true;v.src=URL.createObjectURL(await (await fetch('/v.mp4')).blob());await new Promise((r,j)=>{v.oncanplaythrough=r;v.onerror=()=>j(new Error('cannot play'))});const n=${n},a=${from},b=Math.min(${to},v.duration-.1),k=v.videoWidth/v.videoHeight,h=k<1?620:300,w=Math.round(h*k),cols=k<1?6:4,cv=document.querySelector('canvas');cv.width=w*cols;cv.height=h*Math.ceil(n/cols);const g=cv.getContext('2d');for(let i=0;i<n;i++){const t=a+(b-a)*i/(n-1);await new Promise(r=>{v.onseeked=r;v.currentTime=t});const x=i%cols*w,y=Math.floor(i/cols)*h;g.drawImage(v,x,y,w,h);g.fillStyle='#f0f';g.font='22px sans-serif';g.fillText(t.toFixed(1),x+8,y+h-10)}return{dur:v.duration,w:v.videoWidth,h:v.videoHeight,img:cv.toDataURL('image/jpeg',.85)}})()`);
  writeFileSync(out, Buffer.from(o.img.split(",")[1], "base64")); console.log(o.dur, o.w, o.h);
} finally { await c.close(); s.close(); }
