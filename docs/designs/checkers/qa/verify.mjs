// RootMyPoco checker mockup QA. Runs only in headless Chromium on a cloud runner; never touches a phone or network API.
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
await page.waitForTimeout(420);

const studies = [
  ['safety-scorecard', '01-safety-scorecard', 'Safety Scorecard'],
  ['split-proof', '02-split-proof', 'Split Proof'],
  ['bloom-scan', '03-bloom-scan', 'Bloom Scan'],
  ['evidence-board', '04-evidence-board', 'Evidence Board'],
  ['integrity-passport', '05-integrity-passport', 'Integrity Passport'],
  ['field-notes', '06-field-notes', 'Field Notes']
];
assert.equal(await page.locator('.study').count(), 6);
for (const [id, file, title] of studies) {
  const study = page.locator('#' + id);
  assert.equal((await study.locator('h2').textContent()).trim(), title);
  const phone = study.locator('.phone');
  const box = await phone.boundingBox();
  assert.equal(Math.round(box.width), 430, title + ' phone width');
  assert.equal(Math.round(box.height), 880, title + ' phone height');
  await phone.scrollIntoViewIfNeeded();
  await page.waitForTimeout(100);
  await phone.screenshot({ path: path.join(outDir, file + '.png') });
}
pass('Six distinct study sections render at 430 × 880 with screenshots', 'desktop gallery, DPR 2');

async function layoutReport(id) {
  return await page.locator('#' + id + ' .phone').evaluate(el => {
    const root = el.getBoundingClientRect();
    const overflow = [];
    const clipped = [];
    for (const node of el.querySelectorAll('*')) {
      if (node.closest('.s5-modal')) continue;
      const style = getComputedStyle(node);
      const box = node.getBoundingClientRect();
      if (style.display === 'none' || style.visibility === 'hidden' || box.width === 0 || box.height === 0 || style.position === 'absolute') continue;
      if (box.bottom > root.bottom + 1 || box.right > root.right + 1) {
        overflow.push({ tag: node.tagName, cls: String(node.className).slice(0, 60), bottom: Math.round(box.bottom - root.top), right: Math.round(box.right - root.left), text: (node.textContent || '').trim().slice(0, 45) });
      }
      if (node.children.length === 0 && node.textContent.trim() && style.overflowX === 'hidden' && node.scrollWidth > node.clientWidth + 1) {
        clipped.push({ cls: String(node.className), text: node.textContent.trim().slice(0, 65), scrollW: node.scrollWidth, clientW: node.clientWidth, ellipsis: style.textOverflow === 'ellipsis' });
      }
    }
    return { overflow, clipped };
  });
}
const layouts = {};
for (const [id] of studies) {
  const report = await layoutReport(id);
  layouts[id] = report;
  assert.equal(report.overflow.length, 0, id + ' has no visible content outside the phone: ' + JSON.stringify(report.overflow));
}
pass('No visible default content escapes its phone frame');

/* 01 — accordions */
const s1Cards = page.locator('.s1-card');
assert.equal(await s1Cards.count(), 6);
assert.equal(await page.locator('.s1-card.open').count(), 1);
for (let i = 1; i < 6; i++) {
  const card = s1Cards.nth(i);
  await card.locator('.s1-row').click();
  assert.equal(await page.locator('.s1-card.open').count(), 1);
  assert.ok(await card.evaluate(el => el.classList.contains('open')));
  assert.equal(await card.locator('.s1-row').getAttribute('aria-expanded'), 'true');
  const fits = await card.evaluate((el, idx) => {
    const phone = el.closest('.phone').getBoundingClientRect();
    const foot = el.closest('.phone').querySelector('.s1-foot').getBoundingClientRect();
    const body = el.querySelector('.s1-body').getBoundingClientRect();
    return { footInside: foot.bottom <= phone.bottom, bodyVisible: body.height > 10 };
  }, i);
  assert.ok(fits.footInside && fits.bodyVisible, 'expanded s1 card ' + i + ' fits and shows body');
}
await s1Cards.nth(0).locator('.s1-row').click();
assert.ok(await s1Cards.nth(0).evaluate(el => el.classList.contains('open')));
pass('Safety Scorecard: six evidence cards expand one at a time and stay inside the frame');

/* 02 — terminal replay */
const s2 = page.locator('.phone.s2');
await s2.locator('[data-s2-action="search"]').click();
assert.match(await page.locator('#s2-term-title').textContent(), /RUNNING/);
assert.equal((await s2.locator('[data-s2-action="search"] span').textContent()), 'Searching…');
await page.waitForFunction(() => document.querySelector('#s2-term-title').textContent.includes('COMPLETE'));
assert.match(await page.locator('#s2-term-badge').textContent(), /NO MATCHES/);
assert.match(await page.locator('#s2-term-body').textContent(), /NO TRACES FOUND/);
assert.match(await page.locator('#s2-scanline-text').textContent(), /ABSENCE IS NOT PROOF/);
assert.equal((await s2.locator('[data-s2-action="search"] span').textContent()), 'Search traces');
assert.ok(await s2.locator('.s2-term').evaluate(el => el.scrollHeight <= el.clientHeight + 1), 'trace terminal content fits');
await s2.screenshot({ path: path.join(outDir, 'states', 's2-trace-scan.png') });
await s2.locator('[data-s2-action="verify"]').click();
assert.match(await page.locator('#s2-term-title').textContent(), /RUNNING/);
assert.equal((await s2.locator('[data-s2-action="verify"] span').textContent()), 'Verifying…');
await page.waitForFunction(() => document.querySelector('#s2-term-title').textContent.includes('LAST PROOF'));
assert.match(await page.locator('#s2-term-body').textContent(), /VERIFIED/);
assert.equal(await s2.locator('[data-s2-action="verify"] span').textContent(), 'Verify live root');
assert.ok(await s2.locator('.s2-term').evaluate(el => el.scrollHeight <= el.clientHeight + 1), 'proof terminal content fits');
pass('Split Proof: artifact scan and live-proof actions replay distinct terminal narratives');

/* 03 — bloom gauge replay */
const s3 = page.locator('.phone.s3');
assert.equal((await page.locator('#s3-count').textContent()).trim(), '9/9');
await s3.locator('.s3-fab').click();
assert.equal(await s3.locator('.s3-fab').isDisabled(), true);
assert.equal((await page.locator('#s3-count').textContent()).trim(), '0/9');
assert.equal((await page.locator('#s3-pill').textContent()).trim(), 'SCANNING');
await page.waitForTimeout(1300);
assert.equal((await page.locator('#s3-count').textContent()).trim(), '9/9');
assert.equal((await page.locator('#s3-pill').textContent()).trim(), 'SCAN COMPLETE');
await page.waitForFunction(() => getComputedStyle(document.querySelector('#s3-stamp')).opacity === '1');
assert.equal(await page.locator('#s3-stamp').evaluate(el => getComputedStyle(el).opacity), '1');
assert.equal(await s3.locator('.s3-fab').isDisabled(), false);
const s3Fit = await s3.evaluate(el => {
  const root = el.getBoundingClientRect(); const foot = el.querySelector('.s3-foot').getBoundingClientRect(); const fab = el.querySelector('.s3-fab').getBoundingClientRect(); const brand = el.querySelector('.s3-brandfoot').getBoundingClientRect();
  return { footBottom: Math.round(foot.bottom - root.top), fabTop: Math.round(fab.top - root.top), brandTop: Math.round(brand.top - root.top), footClearsFab: foot.bottom < fab.top, footClearsBrand: foot.bottom < brand.top };
});
assert.ok(s3Fit.footClearsFab && s3Fit.footClearsBrand, 's3 footnote clears the FAB and brand label: ' + JSON.stringify(s3Fit));
layouts['bloom-scan'].fit = s3Fit;
await s3.screenshot({ path: path.join(outDir, 'states', 's3-after-replay.png') });
pass('Bloom Scan: gauge, sequential rows, verdict stamp and replay state complete', JSON.stringify(s3Fit));

/* 04 — inspector rows */
const s4Expected = { boot: 'Verified boot', selinux: 'SELinux policy', attest: 'Hardware-backed key attestation', play: 'Play Integrity verdicts', session: 'Native root session', actions: 'Root-child actions', kernel: 'Kernel identity', su: 'su binaries', props: 'Root-manager properties', mounts: 'System mounts' };
for (const [key, title] of Object.entries(s4Expected)) {
  const row = page.locator(`[data-s4="${key}"]`);
  await row.click();
  assert.equal((await page.locator('#s4-i-title').textContent()).trim(), title);
  assert.equal(await row.getAttribute('aria-pressed'), 'true');
  assert.equal(await page.locator('[data-s4].is-selected').count(), 1);
  const bottom = await page.locator('#s4-inspect').evaluate(el => el.getBoundingClientRect().bottom - el.closest('.phone').getBoundingClientRect().top);
  assert.ok(bottom <= 880, 'inspector for ' + key + ' stays in phone (' + bottom + ')');
  if (key === 'mounts') await page.locator('.phone.s4').screenshot({ path: path.join(outDir, 'states', 's4-artifacts-inspector.png') });
}
await page.locator('[data-s4="session"]').click();
pass('Evidence Board: all ten signals update the inspector with scoped provenance');

/* 05 — tabs, honest Play state, raw JSON sheet */
const s5 = page.locator('#s5-phone');
assert.equal(await s5.getAttribute('data-view'), 'local');
assert.equal((await page.locator('#s5-doc-title').textContent()).trim(), 'On-device evidence');
await s5.locator('[data-s5-tab="play"]').click();
assert.equal(await s5.getAttribute('data-view'), 'play');
assert.equal((await page.locator('#s5-doc-title').textContent()).trim(), 'Google Play Integrity');
assert.equal((await page.locator('#s5-primary-label').textContent()).trim(), 'Server setup required');
assert.equal(await s5.locator('.s5-pane.play .s5-row').count(), 4);
for (const state of await s5.locator('.s5-pane.play .s5-state').allTextContents()) assert.equal(state.trim(), 'NOT CHECKED');
const playFit = await s5.evaluate(el => { const root = el.getBoundingClientRect(); const foot = el.querySelector('.s5-foot').getBoundingClientRect(); return { footBottom: Math.round(foot.bottom - root.top), inside: foot.bottom <= root.bottom }; });
assert.ok(playFit.inside, 'Play tab fits phone: ' + JSON.stringify(playFit));
layouts['integrity-passport'].playFit = playFit;
await page.waitForTimeout(260);
await s5.screenshot({ path: path.join(outDir, 'states', 's5-google-play-not-configured.png') });
await s5.locator('[data-s5-raw]').click();
assert.ok(await page.locator('#s5-modal').evaluate(el => el.classList.contains('is-open')));
assert.equal(await page.locator('#s5-modal').getAttribute('aria-hidden'), 'false');
const playRecord = JSON.parse(await page.locator('#s5-json').textContent());
assert.equal(playRecord.state, 'NOT_CONFIGURED');
assert.equal(playRecord.live_device_data, false);
assert.equal(playRecord.verdicts, null);
assert.equal(playRecord.token_requested, false);
await page.waitForTimeout(280);
await s5.screenshot({ path: path.join(outDir, 'states', 's5-raw-record.png') });
await page.locator('#s5-copy').click();
await page.waitForTimeout(120);
assert.match(await page.locator('#s5-copy').textContent(), /Copied|Select/);
await page.locator('#s5-close').click();
assert.equal(await page.locator('#s5-modal').getAttribute('aria-hidden'), 'true');
await s5.locator('[data-s5-tab="local"]').click();
assert.equal((await page.locator('#s5-doc-title').textContent()).trim(), 'On-device evidence');
await s5.locator('.s5-pane.local .s5-row').first().click();
const localRecord = JSON.parse(await page.locator('#s5-json').textContent());
assert.equal(localRecord.source, 'on-device');
assert.equal(localRecord.live_device_data, false);
assert.equal(localRecord.google_play.state, 'NOT_CONFIGURED');
assert.equal(localRecord.on_device.hardware_key_attestation.security_level, 'TEE');
await page.keyboard.press('Escape');
assert.equal(await page.locator('#s5-modal').getAttribute('aria-hidden'), 'true');
await page.locator('#s5-primary').click();
assert.equal((await page.locator('#s5-primary-label').textContent()).trim(), 'Illustrative preview only');
await page.waitForTimeout(1350);
assert.equal((await page.locator('#s5-primary-label').textContent()).trim(), 'Re-run on-device check');
pass('Integrity Passport: local/Play tabs stay honest, raw JSON is labelled illustrative, copy and close work', JSON.stringify(playFit));

/* 06 — dossier replay + trace copy */
const s6 = page.locator('.phone.s6');
assert.equal(await s6.locator('.s6-event').count(), 5);
assert.equal(await s6.locator('.s6-event.is-hidden').count(), 0);
await s6.locator('#s6-replay').click();
assert.equal((await page.locator('#s6-replay-label').textContent()).trim(), 'Replaying…');
assert.equal(await s6.locator('.s6-replay').isDisabled(), true);
assert.equal(await s6.locator('.s6-event.is-hidden').count(), 5);
assert.ok(await s6.locator('#s6-seal').evaluate(el => el.classList.contains('is-hidden')));
await page.waitForTimeout(520);
const midway = await s6.locator('.s6-event:not(.is-hidden)').count();
assert.ok(midway >= 1 && midway < 5, 'progressive reveal in progress: ' + midway);
await s6.screenshot({ path: path.join(outDir, 'states', 's6-replay-in-progress.png') });
await page.waitForFunction(() => { const b = document.querySelector('#s6-replay'); return !b.disabled && b.textContent.includes('Replay run'); });
assert.equal(await s6.locator('.s6-event.is-hidden').count(), 0);
assert.equal(await s6.locator('#s6-seal').evaluate(el => el.classList.contains('is-hidden')), false);
assert.match(await page.locator('#s6-raw').textContent(), /session-shutdown/);
await s6.locator('#s6-copy').click();
await page.waitForTimeout(120);
assert.match(await page.locator('#s6-copy').textContent(), /Copied|Select/);
pass('Field Notes: five events reveal progressively, seal returns and trace copy responds');

/* No network calls were requested or made by the mockups. */
assert.equal(errors.length, 0, 'browser errors: ' + JSON.stringify(errors));
pass('Zero JavaScript or console errors');
await browser.close();
const report = { ok: true, gallery: 'docs/designs/checkers/index.html', viewport: '1560x1200 @2x', phones: '430x880', checks, layouts, errors };
fs.writeFileSync(path.join(outDir, 'report.json'), JSON.stringify(report, null, 2));
console.log('CHECKER_QA_OK ' + checks.length + ' checks; report=' + path.join(outDir, 'report.json'));
