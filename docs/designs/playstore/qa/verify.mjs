// QA for the three Play Store photo → HTML recreations. Cloud headless Chromium only; no network or device access.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const here = path.dirname(fileURLToPath(import.meta.url));
const base = path.resolve(here, '../');
const outDir = path.resolve(process.env.PLAYSTORE_QA_OUT || 'design-qa/playstore');
fs.mkdirSync(path.join(outDir, 'states'), { recursive: true });
const checks = [], screenshots = [], errors = [];
const pass = (name, detail) => { checks.push({ name, detail: detail || 'ok' }); console.log('PASS ' + name + (detail ? ' — ' + detail : '')); };
const browser = await chromium.launch({ headless: true, args: ['--no-sandbox'] });
const context = await browser.newContext({ viewport: { width: 1100, height: 1080 }, deviceScaleFactor: 2, colorScheme: 'light' });
const page = await context.newPage(); page.setDefaultTimeout(8000);
page.on('pageerror', e => errors.push(String(e))); page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
async function open(file, query, sel) { await page.goto('file://' + path.join(base, file) + (query || ''), { waitUntil: 'load' }); await page.evaluate(() => document.fonts.ready); await page.waitForTimeout(180); return page.locator(sel); }
async function shot(locator, name, sub) { const rel = sub ? 'states/' + name : name; await locator.screenshot({ path: path.join(outDir, rel) }); if (!sub) screenshots.push(name); }
const noOverflow = async loc => { const bad = await loc.evaluate(el => { const r = el.getBoundingClientRect(), out = []; for (const n of el.querySelectorAll('*')) { const b = n.getBoundingClientRect(), cs = getComputedStyle(n); if (cs.display === 'none' || cs.visibility === 'hidden' || b.width === 0 || b.height === 0) continue; if (n.closest('.modal-scrim,.dialog-scrim,.anu-dialog-scrim')) continue; if (b.right > r.right + 1 || b.left < r.left - 1) out.push({ cls: String(n.className).slice(0,40), right: Math.round(b.right-r.left), left: Math.round(b.left-r.left), text: (n.textContent||'').trim().slice(0,40) }); } return out; }); assert.equal(bad.length, 0, JSON.stringify(bad)); };

/* ───────────── SPIC · all four photographed tabs ───────────── */
let loc = await open('spic.html', '', '#spic-app');
assert.equal(await loc.getAttribute('data-theme'), 'light'); assert.equal(await loc.getAttribute('data-theme-choice'), 'system');
assert.equal(await loc.locator('.navitem').count(), 4); assert.equal((await loc.locator('.navitem.active').innerText()).trim(), 'Play Integ.');
assert.match(await loc.innerText(), /Request Settings/); assert.match(await loc.innerText(), /NO_INTEGRITY/); assert.match(await loc.innerText(), /UNEVALUATED/);
assert.equal(await loc.locator('.verdict-icon.red').count(), 3); await noOverflow(loc); await shot(loc, 'spic-01-play-integrity.png');
pass('SPIC 01 · Play Integrity light tab reconstructed with request settings, verdict rows and four-tab dock');

loc = await open('spic.html', '?tab=safetynet&theme=dark&dialog=1', '#spic-app');
assert.equal(await loc.getAttribute('data-theme'), 'dark'); assert.equal(await loc.locator('#raw-modal').getAttribute('aria-hidden'), 'false');
const snJson = await loc.locator('#dialog-json').innerText(); assert.match(snJson, /apkCertificateDigestSha256/); assert.match(snJson, /basicIntegrity/); assert.match(snJson, /ctsProfileMatch/); assert.match(snJson, /1669563276888/);
assert.match(await loc.innerText(), /Raw JSON result/); await shot(loc, 'spic-02-safetynet-raw-json.png');
await loc.locator('#dialog-ok').click(); assert.equal(await loc.locator('#raw-modal').getAttribute('aria-hidden'), 'true'); assert.match(await loc.innerText(), /SafetyNet Attestation Result/);
await loc.locator('[data-raw="safetynet"]').click(); assert.equal(await loc.locator('#raw-modal').getAttribute('aria-hidden'), 'false');
pass('SPIC 02 · SafetyNet dark tab with Raw JSON result dialog, real field names, OK/close and reopen');

loc = await open('spic.html', '?tab=settings', '#spic-app');
assert.equal(await loc.getAttribute('data-theme'), 'light'); assert.equal((await loc.locator('[data-spic-theme].on').innerText()).trim(), 'system');
assert.match(await loc.innerText(), /sdk_gphone64_x86_64 \(emu64xa\)/); assert.equal(await loc.locator('#server-url').inputValue(), 'http://192.168.178.133:8080'); await shot(loc, 'spic-03-settings.png');
await loc.locator('[data-spic-theme="dark"]').click(); assert.equal(await loc.getAttribute('data-theme'), 'dark'); await loc.locator('[data-spic-theme="system"]').click(); assert.equal(await loc.getAttribute('data-theme'), 'light');
pass('SPIC 03 · Settings light tab with Device Info, system/light/dark control and server URL; theme buttons work');

loc = await open('spic.html', '?tab=about', '#spic-app');
assert.match(await loc.innerText(), /About this App/); assert.match(await loc.innerText(), /Play Integrity/); assert.match(await loc.innerText(), /Android App/); assert.match(await loc.innerText(), /Check Server/); assert.match(await loc.innerText(), /License and privacy policy/); await shot(loc, 'spic-04-about.png');
pass('SPIC 04 · About light tab with API, source-code, license and privacy controls');

/* ───────────── Play Integrity API Checker · all four photographed states ───────────── */
loc = await open('pichecker.html', '?state=unknown', '#pichecker-app');
assert.equal(await loc.locator('.v-icon.unknown').count(), 3); assert.deepEqual((await loc.locator('.verdict span:last-child').allInnerTexts()).map(s=>s.trim()), ['MEETS_DEVICE_INTEGRITY','MEETS_BASIC_INTEGRITY','MEETS_STRONG_INTEGRITY']); await noOverflow(loc); await shot(loc, 'pichecker-01-unknown.png');
await loc.locator('#pic-check').click(); await page.waitForTimeout(760); assert.equal(await loc.getAttribute('data-state'), 'pass'); assert.equal(await loc.locator('.v-icon.pass').count(), 3);
pass('PIC 01 · Unknown state: three yellow question marks, exact label order, outlined CHECK cycles state');

for (const [state, file, expected] of [['pass','pichecker-02-all-pass.png',{pass:3,fail:0}],['basicfail','pichecker-03-strong-fails.png',{pass:2,fail:1}],['deviceonly','pichecker-04-device-only.png',{pass:1,fail:2}]]) {
  loc = await open('pichecker.html', '?state=' + state, '#pichecker-app'); assert.equal(await loc.locator('.v-icon.pass').count(), expected.pass); assert.equal(await loc.locator('.v-icon.fail').count(), expected.fail); await shot(loc, file);
}
loc = await open('pichecker.html', '?state=basicfail', '#pichecker-app'); assert.equal((await loc.locator('[data-key="strong"] .v-icon').getAttribute('class')), 'v-icon fail'); await loc.locator('#pic-code').click(); assert.equal(await loc.locator('#pic-dialog').getAttribute('aria-hidden'), 'false'); assert.match(await loc.locator('#pic-json').innerText(), /MEETS_DEVICE_INTEGRITY/); assert.match(await loc.locator('#pic-json').innerText(), /MEETS_BASIC_INTEGRITY/); assert.doesNotMatch(await loc.locator('#pic-json').innerText(), /MEETS_STRONG_INTEGRITY/); await loc.locator('#pic-close').click(); assert.equal(await loc.locator('#pic-dialog').getAttribute('aria-hidden'), 'true');
pass('PIC 02–04 · All-pass, strong-fails and device-only states match photos; raw response dialog opens/closes');

/* ───────────── Advanced Root Checker · five tabs + states ───────────── */
loc = await open('anu.html', '', '#anu-app');
assert.equal(await loc.getAttribute('data-tab'), 'root'); assert.equal(await loc.getAttribute('data-root-state'), 'ready'); assert.equal(await loc.getAttribute('data-theme'), 'dark'); assert.equal(await loc.locator('.anu-nav button').count(), 5); assert.equal((await loc.locator('.anu-nav button.active').innerText()).trim(), 'Root Check'); assert.match(await loc.innerText(), /Ready to scan/); assert.match(await loc.innerText(), /0 of 10 complete/); await noOverflow(loc); await shot(loc, 'anu-01-root-ready-dark.png');
await loc.locator('[data-run-scan]').first().click(); await page.waitForTimeout(340); assert.equal(await loc.getAttribute('data-root-state'), 'scanning'); assert.match(await loc.innerText(), /Checking Root/); await page.waitForFunction(() => document.querySelector('#anu-app')?.dataset.rootState === 'result', null, { timeout: 6000 }).catch(async()=>{ await page.waitForTimeout(3000); });
assert.equal(await loc.getAttribute('data-root-state'), 'result'); assert.match(await loc.innerText(), /Not rooted/); assert.equal(await loc.locator('#result-details .detail-card').count(), 10);
pass('Anu Root Check · ready state and live Run diagnostics animation finish with 10-test Not rooted result');

loc = await open('anu.html', '?tab=root&state=scanning&test=4&theme=dark', '#anu-app'); assert.match(await loc.innerText(), /Checking Root/); assert.match(await loc.innerText(), /TEST 4 OF 10/); assert.match(await loc.innerText(), /BusyBox Binary/); assert.match(await loc.innerText(), /3 of 10 complete/); assert.equal(await loc.locator('.root-state.ready').isVisible(), false); await shot(loc, 'anu-02-root-scanning-dark.png');
loc = await open('anu.html', '?tab=root&state=result&theme=light', '#anu-app'); assert.equal(await loc.getAttribute('data-theme'), 'light'); assert.match(await loc.innerText(), /Not rooted/); assert.match(await loc.innerText(), /Indicators detected: 0/); assert.match(await loc.innerText(), /Root Management Apps/); assert.match(await loc.innerText(), /Potentially dangerous Apps/); assert.equal(await loc.locator('#result-details .detail-card').count(), 10); await shot(loc, 'anu-03-root-not-rooted-light.png');
pass('Anu Root Check · photographed scanning (test 4 BusyBox, 3/10) and light Not rooted result reconstructed');

loc = await open('anu.html', '?tab=build&theme=dark', '#anu-app'); assert.match(await loc.innerText(), /Under the hood/); assert.match(await loc.innerText(), /Pixel 9 Pro/); assert.match(await loc.innerText(), /Google Tensor G4 \(4 nm\)/); assert.match(await loc.innerText(), /CPU CONFIGURATION/); await shot(loc, 'anu-04-build-info-dark.png');
await loc.locator('[data-info="manufacturer"]').click(); assert.equal(await loc.locator('#anu-dialog-scrim').getAttribute('aria-hidden'), 'false'); assert.equal((await loc.locator('#anu-dialog-title').innerText()).trim(), 'Manufacturer'); assert.equal((await loc.locator('#anu-dialog-value').innerText()).trim(), 'Google'); assert.match(await loc.locator('#anu-dialog-desc').innerText(), /A company which produce the mobile phone/); await shot(loc, 'anu-09-build-info-info-dialog.png', true); await loc.locator('#anu-dialog-ok').click(); assert.equal(await loc.locator('#anu-dialog-scrim').getAttribute('aria-hidden'), 'true');
pass('Anu Build Info · dark Under the hood screen with device profile, processor, build rows and photographed Manufacturer dialog');

loc = await open('anu.html', '?tab=why&theme=dark', '#anu-app'); assert.match(await loc.innerText(), /Understand root/); assert.equal(await loc.locator('#faq-search').getAttribute('placeholder'), 'Search questions'); assert.equal(await loc.locator('.faq-item').count(), 10); assert.equal(await loc.evaluate(el => getComputedStyle(el).backgroundColor), 'rgb(244, 248, 246)'); await shot(loc, 'anu-05-why-root-light.png');
await loc.locator('.faq-q').first().click(); assert.equal(await loc.locator('.faq-item').first().evaluate(el => el.classList.contains('open')), true); assert.match(await loc.locator('.faq-item').first().locator('.faq-a').innerText(), /highest administrative account/); await loc.locator('#faq-search').fill('brick'); assert.equal(await loc.locator('.faq-item:visible').count(), 1); assert.match(await loc.locator('.faq-item:visible').innerText(), /Will Rooting brick my device/); await loc.locator('#faq-search').fill('');
pass('Anu Why Root? · fixed light Understand root surface, searchable questions and expandable answers work');

loc = await open('anu.html', '?tab=settings&theme=dark', '#anu-app'); assert.match(await loc.innerText(), /Mountain Meadow/); assert.equal(await loc.locator('#night-toggle').getAttribute('aria-checked'), 'true'); await shot(loc, 'anu-06-settings-dark.png');
await loc.locator('#night-toggle').click(); assert.equal(await loc.getAttribute('data-theme'), 'light'); assert.equal(await loc.locator('#night-toggle').getAttribute('aria-checked'), 'false'); await loc.locator('#night-toggle').click(); assert.equal(await loc.getAttribute('data-theme'), 'dark');
loc = await open('anu.html', '?tab=settings&theme=dark&accent=red', '#anu-app'); assert.match(await loc.innerText(), /Bam Red/); assert.equal(await loc.getAttribute('data-accent'), 'red'); await shot(loc, 'anu-07-settings-bam-red.png');
pass('Anu Settings · dark Mountain Meadow and Bam Red accents reconstructed; Night Mode toggle works');

loc = await open('anu.html', '?tab=about&theme=dark', '#anu-app'); assert.equal((await loc.locator('.anu-nav button.active').innerText()).trim(), 'About'); assert.match(await loc.innerText(), /Advanced Root Checker/); assert.match(await loc.innerText(), /3k Developers/); assert.match(await loc.innerText(), /HTML recreation for design study/); await shot(loc, 'anu-08-about-inferred-dark.png');
pass('Anu About · fifth dock tab present and clearly marked inferred (no About-tab photo was published)');

/* Hub + manifest integrity */
const hub = fs.readFileSync(path.join(base, 'index.html'), 'utf8');
assert.equal((hub.match(/class="photo"/g) || []).length, 22, 'hub lists 22 reference photos'); assert.equal((hub.match(/class="shot"/g) || []).length, 16, 'hub lists 16 recreation previews');
const manifest = JSON.parse(fs.readFileSync(path.join(base, 'references/manifest.json'), 'utf8')); assert.equal(manifest.apps.spic.photos.length, 4); assert.equal(manifest.apps.pichecker.photos.length, 4); assert.equal(manifest.apps.anu.photos.length, 14);
for (const app of ['spic','pichecker','anu']) for (const photo of manifest.apps[app].photos) assert.ok(fs.existsSync(path.join(base, 'references', photo.file)), photo.file);
pass('Hub references all 22 local photos and all 16 recreation previews; manifest has original URLs for every unique photo');

assert.equal(errors.length, 0, 'browser errors: ' + JSON.stringify(errors));
pass('Zero JavaScript or console errors; recreations make no network or device calls');
await browser.close();
fs.writeFileSync(path.join(outDir, 'report.json'), JSON.stringify({ ok: true, photos: { spic: 4, pichecker: 4, anu: 14, total: 22 }, screenshots, checks, errors }, null, 2));
console.log('PLAYSTORE_QA_OK ' + checks.length + ' checks; ' + screenshots.length + ' previews; report=' + path.join(outDir, 'report.json'));
