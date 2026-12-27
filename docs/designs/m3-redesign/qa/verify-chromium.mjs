import { chromium } from 'playwright';
import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';

const root = path.resolve('docs/designs/m3-redesign');
const outDir = path.resolve('design-qa/m3-redesign-chromium');
fs.mkdirSync(outDir, { recursive: true });

const mime = { '.html': 'text/html; charset=utf-8', '.css': 'text/css; charset=utf-8', '.js': 'application/javascript; charset=utf-8' };
const server = http.createServer((req, res) => {
  const urlPath = (req.url || '/').split('?')[0];
  const filePath = path.join(root, urlPath === '/' ? 'index.html' : urlPath);
  if (!fs.existsSync(filePath)) { res.writeHead(404); res.end('Not found'); return; }
  res.writeHead(200, { 'Content-Type': mime[path.extname(filePath)] || 'application/octet-stream' });
  fs.createReadStream(filePath).pipe(res);
});

await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
const { port } = server.address();
const base = `http://127.0.0.1:${port}/index.html`;

const browser = await chromium.launch();
const cases = [
  { name: 'mobile-session-dark', vp: { width: 360, height: 800 }, q: '?dest=session&theme=dark', nav: 'bottom', theme: 'dark', text: 'Temporary root active' },
  { name: 'mobile-session-light', vp: { width: 360, height: 800 }, q: '?dest=session&theme=light', nav: 'bottom', theme: 'light', text: 'Temporary root active' },
  { name: 'tablet-history-dark', vp: { width: 768, height: 1024 }, q: '?dest=history&theme=dark', nav: 'rail', theme: 'dark', text: 'Observed reliability' },
  { name: 'desktop-diagnostics-light', vp: { width: 1440, height: 900 }, q: '?dest=diagnostics&theme=light', nav: 'rail', theme: 'light', text: 'Hardware attestation verified' },
  { name: 'desktop-settings-dark', vp: { width: 1600, height: 900 }, q: '?dest=settings&theme=dark', nav: 'rail', theme: 'dark', text: 'Material You dynamic color' },
];

try {
  for (const c of cases) {
    const page = await browser.newPage({ viewport: c.vp });
    const errors = [];
    page.on('pageerror', e => errors.push(e.message));
    await page.goto(base + c.q, { waitUntil: 'networkidle' });

    const audit = await page.evaluate(() => {
      const vis = el => {
        if (!el || el.hidden) return false;
        const s = getComputedStyle(el);
        if (s.display === 'none' || s.visibility === 'hidden') return false;
        const r = el.getBoundingClientRect();
        return r.width > 0 && r.height > 0;
      };
      const rect = el => {
        const r = el.getBoundingClientRect();
        return { l: r.left, t: r.top, r: r.right, b: r.bottom };
      };
      const hit = (a, b) => !(a.r <= b.l + 1 || a.l >= b.r - 1 || a.b <= b.t + 1 || a.t >= b.b - 1);
      const topBar = document.getElementById('top-app-bar');
      const bottomBar = document.getElementById('bottom-nav');
      const navRail = document.getElementById('nav-rail');
      const compactFab = document.getElementById('compact-fab');
      const railFab = document.querySelector('[data-canonical-fab="rail"]');
      const cards = Array.from(document.querySelectorAll('.m3-card, .m3-terminal')).filter(vis);
      const collisions = [];
      if (vis(topBar)) {
        const tr = rect(topBar);
        cards.forEach((el, i) => { if (hit(tr, rect(el))) collisions.push(`topBar vs card#${i}`); });
        if (vis(navRail) && hit(tr, rect(navRail))) collisions.push('topBar vs navRail');
      }
      if (vis(navRail)) {
        const rr = rect(navRail);
        cards.forEach((el, i) => { if (hit(rr, rect(el))) collisions.push(`navRail vs card#${i}`); });
      }
      if (vis(bottomBar) && vis(compactFab) && hit(rect(bottomBar), rect(compactFab))) {
        collisions.push('bottomBar vs compactFab');
      }
      return {
        theme: document.documentElement.getAttribute('data-theme'),
        bottomVisible: vis(bottomBar),
        railVisible: vis(navRail),
        fabCount: [compactFab, railFab].filter(vis).length,
        overflow: document.documentElement.scrollWidth > window.innerWidth + 1,
        collisions,
        text: document.getElementById('main-content')?.innerText || '',
      };
    });

    if (errors.length) throw new Error(`${c.name} page errors: ${errors.join('; ')}`);
    if (audit.theme !== c.theme) throw new Error(`${c.name} theme mismatch: ${audit.theme}`);
    if (c.nav === 'bottom' && (!audit.bottomVisible || audit.railVisible)) throw new Error(`${c.name} nav mismatch`);
    if (c.nav === 'rail' && (!audit.railVisible || audit.bottomVisible)) throw new Error(`${c.name} nav mismatch`);
    if (audit.fabCount > 1) throw new Error(`${c.name} duplicate FABs: ${audit.fabCount}`);
    if (audit.overflow) throw new Error(`${c.name} horizontal overflow`);
    if (audit.collisions.length) throw new Error(`${c.name} collisions: ${audit.collisions.join(', ')}`);
    if (!audit.text.toLowerCase().includes(c.text.toLowerCase())) throw new Error(`${c.name} missing expected DOM text: ${c.text}`);

    await page.screenshot({ path: path.join(outDir, `${c.name}.png`), fullPage: true });
    console.log(`CHROMIUM PARITY PASS: ${c.name}`);
    await page.close();
  }
} finally {
  await browser.close();
  server.close();
}
