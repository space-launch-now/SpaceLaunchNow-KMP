// Renders the App Store screenshots from plan.json and the raw device captures.
//
// Usage: node render.mjs [--set iphone|ipad|both] [--out <folder>] [--only <id,id>] [--contact-sheet]
//
// Input:  raw/<set>/<shot id>.png   a real capture from the device (see README.md)
// Output: <out>/<set>/<shot id>.png (default out: ./out, ignored by git)
//         <out>/contact-<set>.png   with --contact-sheet: all shots side by side
//
// A shot with no raw capture is drawn with a labelled wireframe and a DRAFT tag, so the
// caption, order and look can be judged before the captures exist. A DRAFT shot is never
// store-ready: the tool prints each one and exits with code 2 if any is left.
//
// Needs Playwright and sharp. Uses a local install, else the Tycho checkout
// (set TYCHO_NODE_MODULES to point elsewhere), the same way Contracts brand/social does.
import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);
// Walk up from this folder (a worktree sits one level deeper) to find a SpaceLaunchNow-Tycho checkout.
function findTycho() {
  for (let d = here, i = 0; i < 6; i++, d = path.dirname(d)) {
    const hit = path.join(d, 'SpaceLaunchNow-Tycho', 'node_modules');
    if (fs.existsSync(hit)) return hit;
  }
  return path.join(here, 'node_modules');
}
const TYCHO = process.env.TYCHO_NODE_MODULES || findTycho();
function load(name) {
  try { return require(name); } catch { /* fall through */ }
  const pnpm = path.join(TYCHO, '.pnpm');
  const hit = fs.existsSync(pnpm) ? fs.readdirSync(pnpm).find((d) => d.startsWith(name + '@')) : null;
  return require(hit ? path.join(pnpm, hit, 'node_modules', name) : path.join(TYCHO, name));
}

// SLN Web Night tokens (Contracts brand/social/tokens.json).
const C = {
  canvas: '#030916', panel: '#0a1424', panel2: '#111e33', rule: '#1f2c44', ruleStrong: '#5a6c8c',
  ink: '#eef2f8', muted: '#9aa8bf', accent: '#6ab2ff', accentFill: '#239dff', premium: '#ffd700',
};

const args = process.argv.slice(2);
const opt = (name, dflt) => { const i = args.indexOf(`--${name}`); return i >= 0 ? args[i + 1] : dflt; };
const plan = JSON.parse(fs.readFileSync(path.join(here, 'plan.json'), 'utf8'));
const sets = opt('set', 'both') === 'both' ? Object.keys(plan.sizes) : [opt('set')];
for (const set of sets) {
  if (!plan.sizes[set]) { console.error(`Unknown set "${set}". Use: ${Object.keys(plan.sizes).join(', ')}, both.`); process.exit(1); }
}
const outDir = path.resolve(opt('out', path.join(here, 'out')));
const only = opt('only', '') ? opt('only').split(',') : null;
const sheet = args.includes('--contact-sheet');
// Fonts go in as data URIs: a page set with setContent cannot load file:// fonts.
const fontUrl = (f) => 'data:font/woff2;base64,' + fs.readFileSync(path.join(here, 'fonts', f)).toString('base64');

const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const headline = (s, accent) => (accent && s.includes(accent) ? esc(s).replace(esc(accent), `<em>${esc(accent)}</em>`) : esc(s));

function html(shot, size, raw) {
  const u = size.w / 1290; // every length scales from the iPhone design
  const dw = size.deviceW; // device width, from plan.json
  const dh = Math.round(dw * (size.h / size.w));
  const screen = raw
    ? `<img src="data:image/png;base64,${fs.readFileSync(raw).toString('base64')}" style="width:100%;height:100%;object-fit:cover;object-position:top">`
    : `<div class="wire"><b>DRAFT</b><span>Capture needed</span><p>${esc(shot.screen)}</p>
         <i></i><i></i><i style="width:62%"></i><i></i><i style="width:78%"></i></div>`;
  return `<!doctype html><meta charset="utf-8"><style>
  @font-face{font-family:SG;src:url("${fontUrl('schibsted-grotesk-latin-wght-normal.woff2')}");font-weight:400 900}
  @font-face{font-family:PM;src:url("${fontUrl('ibm-plex-mono-latin-500-normal.woff2')}");font-weight:500}
  *{box-sizing:border-box;margin:0}
  html,body{width:${size.w}px;height:${size.h}px;overflow:hidden;background:${C.canvas}}
  .c{position:relative;width:${size.w}px;height:${size.h}px;overflow:hidden;font-family:SG,sans-serif;
     background:radial-gradient(${1300 * u}px ${1000 * u}px at 50% 0%,rgba(35,157,255,.30),transparent 62%),${C.canvas}}
  .txt{position:absolute;left:${90 * u}px;right:${90 * u}px;top:${150 * u}px}
  h1{font-size:${size.headSize}px;line-height:1.03;font-weight:800;letter-spacing:-.02em;color:${C.ink}}
  h1 em{font-style:normal;color:${C.accent}}
  p.sub{margin-top:${34 * u}px;font-size:${size.subSize}px;line-height:1.25;color:${C.muted};font-weight:500}
  .tag{position:absolute;right:${90 * u}px;top:${70 * u}px;font:500 ${34 * u}px PM,monospace;color:${C.premium};
     border:${3 * u}px solid ${C.premium};border-radius:99px;padding:${6 * u}px ${22 * u}px}
  .dev{position:absolute;left:${(size.w - dw) / 2}px;top:${size.deviceTop}px;width:${dw}px;height:${dh}px;
     border-radius:${110 * u}px;background:#000;padding:${22 * u}px;border:${4 * u}px solid ${C.ruleStrong};
     box-shadow:0 0 ${160 * u}px rgba(35,157,255,.25)}
  .scr{width:100%;height:100%;border-radius:${90 * u}px;overflow:hidden;background:${C.panel}}
  .wire{position:relative;width:100%;height:100%;padding:${120 * u}px ${70 * u}px;font-family:SG;color:${C.muted}}
  .wire b{position:absolute;right:${50 * u}px;top:${50 * u}px;font:500 ${40 * u}px PM;color:${C.canvas};background:${C.accent};padding:${6 * u}px ${24 * u}px;border-radius:99px}
  .wire span{display:block;font:500 ${44 * u}px PM;color:${C.accent};margin-top:${40 * u}px}
  .wire p{font-size:${64 * u}px;font-weight:700;color:${C.ink};margin:${20 * u}px 0 ${90 * u}px;line-height:1.15}
  .wire i{display:block;height:${150 * u}px;border-radius:${28 * u}px;background:${C.panel2};border:${2 * u}px solid ${C.rule};margin-bottom:${40 * u}px}
  </style><div class="c">
  ${shot.premium ? '<div class="tag">PREMIUM FEATURE</div>' : ''}
  <div class="txt"><h1>${headline(shot.headline, shot.accent)}</h1><p class="sub">${esc(shot.sub)}</p></div>
  <div class="dev"><div class="scr">${screen}</div></div></div>`;
}

const sharp = load('sharp');
const { chromium } = load('playwright');
const browser = await chromium.launch();
const drafts = [];
for (const set of sets) {
  const size = plan.sizes[set];
  fs.mkdirSync(path.join(outDir, set), { recursive: true });
  const files = [];
  for (const shot of plan.shots) {
    if (only && !only.includes(shot.id)) continue;
    const rawPath = path.join(here, 'raw', set, `${shot.id}.png`);
    const raw = fs.existsSync(rawPath) ? rawPath : null;
    if (!raw) drafts.push(`${set}/${shot.id}`);
    const page = await browser.newPage({ viewport: { width: size.w, height: size.h } });
    await page.setContent(html(shot, size, raw), { waitUntil: 'load' });
    await page.evaluate(() => document.fonts.ready);
    const file = path.join(outDir, set, `${shot.id}.png`);
    await page.screenshot({ path: file, clip: { x: 0, y: 0, width: size.w, height: size.h } });
    await page.close();
    files.push(file);
    console.log('rendered', path.relative(process.cwd(), file), raw ? '' : '(DRAFT, no raw capture)');
  }
  if (sheet && files.length) {
    const cw = 330, ch = Math.round(cw * size.h / size.w), gap = 16, cols = 5, rows = Math.ceil(files.length / cols);
    const tiles = await Promise.all(files.map(async (f, i) => ({
      input: await sharp(f).resize(cw, ch).png().toBuffer(),
      left: gap + (i % cols) * (cw + gap), top: gap + Math.floor(i / cols) * (ch + gap),
    })));
    await sharp({ create: { width: gap + cols * (cw + gap), height: gap + rows * (ch + gap), channels: 3, background: '#000' } })
      .composite(tiles).png().toFile(path.join(outDir, `contact-${set}.png`));
    console.log('contact sheet', `contact-${set}.png`);
  }
}
await browser.close();
if (drafts.length) { console.warn(`\n${drafts.length} DRAFT shot(s) with no raw capture: not store-ready.`); process.exit(2); }
