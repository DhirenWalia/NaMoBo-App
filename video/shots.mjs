// Takes the README's screenshots from the local website (npm run dev), with a throwaway demo family.
import { writeFileSync } from "node:fs"; import { openChrome, sleep } from "./cdp.mjs";
const c = await openChrome(), S = "http://localhost:3000";
const until = async (ok) => { for (let i = 0; i < 100; i++) { if (await c.run(ok).catch(() => false)) return; await sleep(200); } throw new Error("waited too long: " + ok); };
const go = async (u, ok) => { await c.send("Page.navigate", { url: S + u }); await until(ok); };
const click = (t) => c.run(`[...document.querySelectorAll('button,a')].find((b) => b.innerText.trim().startsWith(${JSON.stringify(t)})).click()`);
const shot = async (name, clip) => { await sleep(700); const r = await c.send("Page.captureScreenshot", { format: "jpeg", quality: 86, ...(clip && { clip: { ...clip, scale: 1 }, captureBeyondViewport: true }) }); writeFileSync(`../docs/images/${name}.jpg`, Buffer.from(r.data, "base64")); };
try {
  await c.send("Page.enable"); await c.send("Emulation.setDeviceMetricsOverride", { width: 1280, height: 760, deviceScaleFactor: 1.5, mobile: false });
  await c.send("Page.addScriptToEvaluateOnNewDocument", { source: "addEventListener('DOMContentLoaded', () => { const s = document.createElement('style'); s.textContent = 'nextjs-portal{display:none!important}::-webkit-scrollbar{display:none}'; document.head.append(s); })" });
  await go("/", "document.querySelector('h1') && document.fonts.status === 'loaded'"); await sleep(1500); await shot("home");
  await go("/try", "[...document.querySelectorAll('button')].some((b) => b.innerText === 'Start the demo' && !b.disabled)");
  await click("Start the demo"); await until("!!localStorage.getItem('namobo.family')");
  await go("/parent", "!!document.querySelector('input[type=password]')");
  await c.run("document.querySelector('input[type=password]').focus()"); await c.send("Input.insertText", { text: "1234" }); await sleep(300); await click("Open"); await until("!!document.querySelector('.child')"); await sleep(1200);
  const b = await c.run("(() => { const r = document.querySelector('.child').getBoundingClientRect(), n = document.querySelector('.coach').getBoundingClientRect(); return { x: r.x - 16, y: r.y + scrollY - 16, width: r.width + 32, height: n.y - r.y + 16 }; })()"); await shot("parent", b);
} finally { await c.close(); }
