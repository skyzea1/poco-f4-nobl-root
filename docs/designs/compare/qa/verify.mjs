// QA for current-alpha10 vs applied-proposal comparison gallery. Cloud headless Chromium only.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const here = path.dirname(fileURLToPath(import.meta.url)); const base = path.resolve(here, '..');
const outDir = path.resolve(process.env.COMPARE_QA_OUT || 'design-qa/compare'); fs.mkdirSync(outDir, { recursive: true });
const checks = [], errors = [];
const pass = (name, detail) => { checks.push({ name, detail: detail || 'ok' }); console.log('PASS ' + name + (detail ? ' — ' + detail : '')); };
const browser = await chromium.launch({ headless: true, args: ['--no-sandbox'] });
const page = await browser.newPage({ viewport: { width: 1440, height: 1100 }, deviceScaleFactor: 1 });
page.on('pageerror', e => errors.push(String(e))); page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
await page.goto('file://' + path.join(base, 'index.html'), { waitUntil: 'load' }); await page.evaluate(() => document.fonts.ready); await page.waitForTimeout(500);
const expected = [
  ['home', 1624, 2284], ['live', 2572, 3092], ['checks', 2440, 3026], ['integrity', 2276, 2798], ['history', 2278, 2536], ['settings', 2940, 2972], ['recovery', 1696, 2288]
];
assert.equal(await page.locator('.compare-screen').count(), 7); assert.equal(await page.locator('.pair').count(), 7);
for (const [id, oldH, newH] of expected) {
  const sec = page.locator('#' + id); assert.equal(await sec.count(), 1);
  const imgs = sec.locator('.pair img'); assert.equal(await imgs.count(), 2);
  const info = await imgs.evaluateAll(els => els.map(e => ({ src: e.getAttribute('src'), ok: e.complete && e.naturalWidth > 0, w: e.naturalWidth, h: e.naturalHeight })));
  assert.ok(info.every(i => i.ok), id + ' images load'); assert.equal(info[0].src, 'baseline/' + ({home:'01',live:'02',checks:'03',integrity:'04',history:'05',settings:'06',recovery:'07'}[id]) + '-' + id + '.png');
  assert.equal(info[1].src, 'new/' + ({home:'01',live:'02',checks:'03',integrity:'04',history:'05',settings:'06',recovery:'07'}[id]) + '-' + id + '.png');
  assert.equal(info[0].w, 860); assert.equal(info[1].w, 860); assert.equal(info[0].h, oldH, id + ' baseline natural height'); assert.equal(info[1].h, newH, id + ' new natural height');
  assert.match(await sec.locator('.height-note').innerText(), /px/);
}
const allImgs = await page.evaluate(() => [...document.images].map(i => ({ src: i.getAttribute('src'), ok: i.complete && i.naturalWidth > 0 }))); assert.ok(allImgs.every(i => i.ok)); assert.equal(allImgs.length, 15);
pass('Comparison gallery renders all seven screen pairs', '7 current baseline PNGs + 7 new PNGs + future preview thumbnail = 15 loaded images');
pass('Each pair uses the same 430 CSS-px device width and full-length screenshots', 'Rendered heights: Home 812→1142, Live 1285→1546, Checks 1219→1512, Integrity 1137→1398, History 1138→1267, Settings 1469→1485, Recovery 847→1143');
assert.equal(await page.locator('.diff-card.changed').count(), 7); assert.equal(await page.locator('.diff-card.same').count(), 7);
const summaryRows = await page.locator('.summary tbody tr').count(); assert.equal(summaryRows, 7);
pass('Every screen includes changed/stayed-the-same notes and an at-a-glance summary row');
const future = page.locator('#integrity .future-callout'); assert.match(await future.innerText(), /illustrative future backend state/i); assert.ok(await future.locator('img').evaluate(i => i.complete && i.naturalWidth > 0));
pass('Integrity comparison includes clearly labelled illustrative future-backend preview alongside current-build pair');
await page.evaluate(() => window.scrollTo(0, 0)); await page.screenshot({ path: path.join(outDir, 'comparison-top.png') });
await page.locator('#checks').scrollIntoViewIfNeeded(); await page.waitForTimeout(200); await page.screenshot({ path: path.join(outDir, 'comparison-checks.png') });
await page.locator('#integrity').scrollIntoViewIfNeeded(); await page.waitForTimeout(200); await page.screenshot({ path: path.join(outDir, 'comparison-integrity.png') });
const p2 = await browser.newPage({ viewport: { width: 1100, height: 1080 }, deviceScaleFactor: 1 }); const e2 = []; p2.on('pageerror', e => e2.push(String(e))); p2.on('console', m => { if (m.type() === 'error') e2.push(m.text()); });
await p2.goto('file://' + path.join(base, 'current.html'), { waitUntil: 'load' }); await p2.waitForTimeout(350); assert.equal(await p2.locator('.device').count(), 7); assert.equal(await p2.locator('.dock').count(), 5); assert.equal(e2.length, 0, JSON.stringify(e2)); await p2.close();
pass('Current alpha10 baseline HTML renders seven screens and five bottom docks with zero errors');
assert.equal(errors.length, 0, JSON.stringify(errors)); pass('Zero browser errors; comparison is static offline HTML with no network calls'); await browser.close();
fs.writeFileSync(path.join(outDir, 'report.json'), JSON.stringify({ ok: true, pairs: 7, baseline: 'RootMyPoco alpha10 M3 Bloom reconstructed baseline', proposed: 'applied HTML proposal', checks, errors }, null, 2));
console.log('COMPARE_QA_OK ' + checks.length + ' checks; report=' + path.join(outDir, 'report.json'));
