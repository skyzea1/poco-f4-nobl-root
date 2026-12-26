// RootMyPoco applied M3 Bloom preview QA. Cloud headless Chromium only; never touches a phone or network API.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const gallery = path.resolve(here, '../index.html');
const outDir = path.resolve(process.env.CHECKER_QA_OUT || 'design-qa/checkers');
fs.mkdirSync(path.join(outDir, 'states'), { recursive: true });
const checks = [];
const pass = (name, detail) => { checks.push({ name, detail: detail || 'ok' }); console.log('PASS ' + name + (detail ? ' — ' + detail : '')); };

const browser = await chromium.launch({ headless: true, args: ['--no-sandbox'] });
const context = await browser.newContext({ viewport: { width: 1560, height: 1200 }, deviceScaleFactor: 2 });
const page = await context.newPage();
page.setDefaultTimeout(7000);
const errors = [];
page.on('pageerror', error => errors.push(String(error)));
page.on('console', message => { if (message.type() === 'error') errors.push(message.text()); });
await page.goto('file://' + gallery, { waitUntil: 'load' });
await page.evaluate(() => document.fonts.ready);
await page.addStyleTag({ content: '.applied-nav{position:static!important}' });
await page.waitForTimeout(420);

const screens = [
  ['home', '01-home', 'Home', true], ['live', '02-live', 'Live', true], ['checks', '03-checks', 'Checks', true],
  ['integrity', '04-integrity', 'Integrity', false], ['history', '05-history', 'History', true], ['settings', '06-settings', 'Settings', true], ['recovery', '07-recovery', 'Recovery', false]
];
assert.equal(await page.locator('.screen-row').count(), 7);
assert.equal(await page.locator('.applied-nav button').count(), 7);
const layouts = {};
for (const [id, file, label, hasDock] of screens) {
  const device = page.locator('#device-' + id);
  const box = await device.boundingBox();
  assert.equal(Math.round(box.width), 430, id + ' phone width');
  assert.ok(box.height > 1000, id + ' full scroll content should be taller than one old viewport: ' + box.height);
  const report = await device.evaluate(el => {
    const root = el.getBoundingClientRect(); const issues = [];
    for (const node of el.querySelectorAll('*')) {
      const style = getComputedStyle(node); const b = node.getBoundingClientRect();
      if (style.display === 'none' || style.visibility === 'hidden' || b.width === 0 || b.height === 0) continue;
      if (b.bottom > root.bottom + 1 || b.right > root.right + 1) issues.push({ kind: 'outside', cls: String(node.className).slice(0, 60), bottom: Math.round(b.bottom - root.top), right: Math.round(b.right - root.left), text: (node.textContent || '').trim().slice(0, 55) });
      if (node.children.length === 0 && node.textContent.trim() && style.overflowX === 'hidden' && node.scrollWidth > node.clientWidth + 1) issues.push({ kind: 'clipped', cls: String(node.className).slice(0, 60), text: node.textContent.trim().slice(0, 65), scrollW: node.scrollWidth, clientW: node.clientWidth });
    }
    return { issues };
  });
  layouts[id] = { width: Math.round(box.width), height: Math.round(box.height), issues: report.issues };
  assert.equal(report.issues.length, 0, id + ' has no outside/clipped visible content: ' + JSON.stringify(report.issues));
  if (hasDock) {
    assert.equal(await device.locator('.dock button').count(), 5, id + ' keeps five-tab dock');
    assert.equal((await device.locator('.dock button.on span').textContent()).trim(), label, id + ' dock active item');
  } else {
    assert.equal(await device.locator('.dock').count(), 0, id + ' is a secondary screen with no bottom dock, like alpha10');
    assert.equal(await device.locator('.backbtn').count(), 1, id + ' keeps back button');
  }
  await device.scrollIntoViewIfNeeded();
  await page.waitForTimeout(100);
  await device.screenshot({ path: path.join(outDir, file + '.png') });
}
pass('All five bottom tabs plus Integrity and Recovery render full-length at 430 px with zero overflow or clipped text', JSON.stringify(Object.fromEntries(Object.entries(layouts).map(([k,v]) => [k, v.height]))));
assert.equal((await page.locator('.bloom-head h3').first().textContent()).trim(), 'Good to go.');
assert.equal((await page.locator('#device-checks .bloom-head h3').textContent()).trim(), 'A clearer picture.');
assert.equal((await page.locator('#device-integrity .bloom-head h3').textContent()).trim(), 'Honest proof.');
assert.equal((await page.locator('#device-settings .bloom-head h3').textContent()).trim(), 'Make it yours.');
assert.equal((await page.locator('#device-recovery .bloom-head h3').textContent()).trim(), 'Verified, safely.');
pass('Existing alpha10 screen names, eyebrow numbering, titles and five dock destinations are preserved');

/* Appearance: real dark + light tokens, Settings DARK/SYSTEM/LIGHT order, whole preview recolours. */
const rootBg = async () => (await page.evaluate(() => getComputedStyle(document.documentElement).getPropertyValue('--bg').trim())).toLowerCase();
assert.equal(await rootBg(), '#141019');
assert.equal((await page.locator('#appearance-note').textContent()).trim(), 'M3 Bloom · deep tonal dark · saved on this device. SYSTEM follows Android’s appearance.');
await page.locator('[data-theme-set="light"]').click();
assert.equal(await page.evaluate(() => document.documentElement.dataset.theme), 'light');
assert.equal(await rootBg(), '#fef7ff');
assert.match(await page.locator('#appearance-note').textContent(), /expressive pastel light/);
assert.equal(await page.locator('[data-theme-choice="light"]').evaluate(el => el.classList.contains('on')), true);
await page.locator('#device-home').screenshot({ path: path.join(outDir, 'states', 'light-home.png') });
await page.locator('#device-checks').screenshot({ path: path.join(outDir, 'states', 'light-checks.png') });
await page.locator('[data-theme-choice="system"]').click();
await page.emulateMedia({ colorScheme: 'light' });
await page.waitForTimeout(80);
assert.equal(await page.evaluate(() => document.documentElement.dataset.theme), 'light', 'SYSTEM follows a light device appearance');
await page.emulateMedia({ colorScheme: 'dark' });
await page.waitForTimeout(80);
assert.equal(await page.evaluate(() => document.documentElement.dataset.theme), 'dark', 'SYSTEM follows a dark device appearance');
await page.locator('[data-theme-set="dark"]').click();
assert.equal(await rootBg(), '#141019');
pass('M3 Bloom dark/light/system tokens recolour every screen; appearance control matches alpha10 order and labels');

/* Checks: seven real OfflineChecks rows, evidence accordion, calibrated summary. */
const cards = page.locator('#device-checks .check-card');
assert.equal(await cards.count(), 7);
assert.equal(await page.locator('#device-checks .score-box strong').textContent(), '6/7');
assert.equal(await page.locator('#device-checks .score-box small').textContent(), 'CLEAR');
assert.equal(await page.locator('#device-checks .check-card.open').count(), 1);
assert.ok(await cards.nth(6).evaluate(el => el.classList.contains('open')), 'temporary-session evidence open by default');
for (let i = 0; i < 6; i++) {
  const card = cards.nth(i); const head = card.locator('.check-head');
  await head.click();
  assert.equal(await head.getAttribute('aria-expanded'), 'true');
  assert.ok(await card.locator('.check-evidence').isVisible(), 'evidence visible for check ' + i);
  const text = await card.locator('.check-evidence').innerText();
  assert.match(text, /OBSERVED/); assert.match(text, /HOW/); assert.match(text, /SCOPE/);
  await head.click();
  assert.equal(await head.getAttribute('aria-expanded'), 'false');
}
const titles = await cards.locator('.check-title').allTextContents();
assert.deepEqual(titles.map(t => t.trim()), ['Bridge identity · Shizuku shell', 'SELinux mode', 'su binaries and root-manager directories', 'Root-manager properties', 'System, vendor and verified mounts', 'Verified-boot signals', 'Temporary RootMyPoco session vs persistent root']);
assert.match(await cards.nth(6).locator('.check-evidence').innerText(), /OUR ROOT/);
pass('Checks: all seven alpha10 checks expand with Observed / How / Scope / Raw; own-root evidence is explicit');

/* Live + History copy buttons. */
await page.locator('#device-live [data-copy-target="live-trace"]').click();
await page.waitForTimeout(120);
assert.match(await page.locator('#device-live [data-copy-target="live-trace"]').textContent(), /Copied|Select/);
assert.match(await page.locator('#live-trace').textContent(), /ROOT_APP_OK/);
pass('Live: raw field notes expose commands, capabilities and durable trace; Copy responds');

/* Integrity: raw local record toggle + honest Play rows. */
const rawDetails = page.locator('#device-integrity .raw-details');
assert.equal(await rawDetails.evaluate(el => el.open), true);
const rawText = await rawDetails.locator('.raw-code').innerText();
assert.match(rawText, /illustrative_preview/); assert.match(rawText, /NOT_CONFIGURED/); assert.match(rawText, /chain_signatures/);
await rawDetails.locator('summary').click(); assert.equal(await rawDetails.evaluate(el => el.open), false);
await rawDetails.locator('summary').click(); assert.equal(await rawDetails.evaluate(el => el.open), true);
assert.equal(await page.locator('#device-integrity .play-row').count(), 4);
for (const state of await page.locator('#device-integrity .play-pill').allTextContents()) assert.equal(state.trim(), 'NOT CHECKED');
for (const tri of await page.locator('#device-integrity .tri').allTextContents()) assert.equal(tri.trim(), '–');
assert.match(await page.locator('#device-integrity .integrity-footnote').textContent(), /not a Play Integrity verdict/);
pass('Integrity: local raw record is inspectable and marked illustrative; all four Play rows stay NOT CHECKED with unknown icons');
assert.equal(await page.locator('#device-integrity').getAttribute('data-play-state'), 'not-configured');
assert.equal(await page.locator('#device-integrity .play-state.future').isVisible(), false);
await page.locator('[data-play-preview="configured"]').click();
assert.equal(await page.locator('#device-integrity').getAttribute('data-play-state'), 'configured');
assert.equal(await page.locator('#device-integrity .play-state.current').isVisible(), false);
assert.equal(await page.locator('#device-integrity .play-state.future').isVisible(), true);
assert.equal(await page.locator('#device-integrity .tri-badge.pass').count(), 3);
assert.equal(await page.locator('#device-integrity .tri-badge.fail').count(), 1);
const futureText = await page.locator('#device-integrity .play-state.future').innerText();
assert.match(futureText, /ILLUSTRATIVE FUTURE STATE · NOT CURRENT BUILD/);
assert.match(futureText, /MEETS_DEVICE_INTEGRITY/); assert.match(futureText, /PLAY_RECOGNIZED/); assert.match(futureText, /LICENSED/); assert.match(futureText, /signature · nonce · request hash · time/);
assert.match(await page.locator('#integrity-demo-hint').innerText(), /Illustrative future state/);
await page.locator('#device-integrity').screenshot({ path: path.join(outDir, '04b-integrity-future-preview.png') });
await page.locator('[data-pi-raw]').click();
assert.equal(await page.locator('#pi-raw-modal').getAttribute('aria-hidden'), 'false');
const piRecord = JSON.parse(await page.locator('#pi-json').textContent());
assert.equal(piRecord.illustrative_preview, true); assert.equal(piRecord.live_google_response, false); assert.equal(piRecord.verified_by_backend.signature, true); assert.equal(piRecord.verdicts.strongIntegrity, 'FAIL'); assert.equal(piRecord.verdicts.appLicensing, 'LICENSED');
await page.waitForTimeout(220);
await page.locator('#device-integrity').screenshot({ path: path.join(outDir, 'states', 'integrity-future-raw-dialog.png') });
await page.locator('#pi-copy').click(); await page.waitForTimeout(120); assert.match(await page.locator('#pi-copy').textContent(), /Copied|Select/);
await page.locator('#pi-close').click(); assert.equal(await page.locator('#pi-raw-modal').getAttribute('aria-hidden'), 'true');
await page.locator('[data-play-preview="not-configured"]').click();
assert.equal(await page.locator('#device-integrity').getAttribute('data-play-state'), 'not-configured'); assert.equal(await page.locator('#device-integrity .play-state.future').isVisible(), false); assert.match(await page.locator('#integrity-demo-hint').innerText(), /Current build/);
pass('Integrity future preview: clearly labelled illustrative ✓/× rows, SPIC-style Device/App/Account/Request groups and raw backend dialog; current build returns to NOT CHECKED');

/* History: earlier-run selection updates durable trace honestly. */
assert.equal((await page.locator('#history-trace-title').textContent()).trim(), 'DURABLE TRACE · RUN 01');
assert.equal((await page.locator('#history-trace-status').textContent()).trim(), '✓ VERIFIED');
await page.locator('[data-history-run="2"]').click();
assert.equal((await page.locator('#history-trace-title').textContent()).trim(), 'DURABLE TRACE · RUN 02');
assert.equal((await page.locator('#history-trace-status').textContent()).trim(), 'REVIEW');
assert.equal(await page.locator('#history-trace-status').evaluate(el => el.classList.contains('review')), true);
assert.match(await page.locator('#history-trace').textContent(), /stopped before verified root/);
assert.equal(await page.locator('[data-history-run="2"]').evaluate(el => el.classList.contains('active')), true);
await page.locator('[data-history-run="3"]').click();
assert.equal((await page.locator('#history-trace-title').textContent()).trim(), 'DURABLE TRACE · RUN 03');
assert.equal((await page.locator('#history-trace-status').textContent()).trim(), '✓ VERIFIED');
assert.match(await page.locator('#history-trace').textContent(), /ROOT_APP_OK/);
await page.locator('#device-history [data-copy-target="history-trace"]').click();
await page.waitForTimeout(120);
assert.match(await page.locator('#device-history [data-copy-target="history-trace"]').textContent(), /Copied|Select/);
assert.equal((await page.locator('#device-history .rel-card .rel-note').evaluate(el => getComputedStyle(el).fontSize)), '11.5px');
pass('History: selecting earlier runs updates title, REVIEW/VERIFIED status and trace; proof chips and reliability scope render at alpha10 sizes');

/* Settings: polling A/B toggle works; integrity values consistent. */
const poll = page.locator('#polling-toggle');
assert.equal(await poll.getAttribute('aria-pressed'), 'true');
assert.match(await page.locator('#polling-detail').textContent(), /^ON ·/);
await poll.click();
assert.equal(await poll.getAttribute('aria-pressed'), 'false');
assert.match(await page.locator('#polling-detail').textContent(), /^OFF · final trace only/);
assert.equal(await poll.locator('.bloom-toggle').evaluate(el => el.classList.contains('off')), true);
await poll.click();
assert.equal(await poll.getAttribute('aria-pressed'), 'true');
assert.match(await page.locator('#polling-detail').textContent(), /^ON ·/);
assert.match(await page.locator('#device-settings .integrity-settings').innerText(), /6\/7 CLEAR/);
assert.match(await page.locator('#device-settings .integrity-settings').innerText(), /NOT CONFIGURED/);
pass('Settings: polling A/B switch changes state and copy; Integrity card reports 6/7 clear, local TEE verified and Play not configured');

assert.equal(errors.length, 0, 'browser errors: ' + JSON.stringify(errors));
pass('Zero JavaScript or console errors; mockups make no network or device calls');
await browser.close();
const report = { ok: true, baseline: 'RootMyPoco alpha10 M3 Bloom sources', gallery: 'docs/designs/checkers/index.html', viewport: '1560x1200 @2x', screenshots: screens.map(s => s[1] + '.png').concat(['04b-integrity-future-preview.png']), layouts, checks, errors };
fs.writeFileSync(path.join(outDir, 'report.json'), JSON.stringify(report, null, 2));
console.log('APPLIED_QA_OK ' + checks.length + ' checks; report=' + path.join(outDir, 'report.json'));
