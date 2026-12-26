/* RootMyPoco checker studies — original, dependency-free mockup interactions. No network or device access. */
(function () {
  'use strict';
  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
  const reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  async function copyText(text) {
    try {
      if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(text);
        return true;
      }
    } catch (err) { /* fall through to the selection fallback */ }
    try {
      const area = document.createElement('textarea');
      area.value = text;
      area.setAttribute('readonly', '');
      area.style.cssText = 'position:fixed;left:-9999px;top:0;opacity:0';
      document.body.appendChild(area);
      area.select();
      const ok = document.execCommand('copy');
      area.remove();
      return ok;
    } catch (err) { return false; }
  }

  /* Gallery navigation */
  const navButtons = $$('.review-nav button');
  navButtons.forEach(btn => btn.addEventListener('click', () => {
    navButtons.forEach(b => b.classList.toggle('is-active', b === btn));
    const target = document.getElementById(btn.dataset.goto);
    if (target) target.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'start' });
  }));
  if ('IntersectionObserver' in window) {
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) navButtons.forEach(b => b.classList.toggle('is-active', b.dataset.goto === entry.target.id));
      });
    }, { rootMargin: '-12% 0px -70% 0px', threshold: 0 });
    $$('.study').forEach(study => observer.observe(study));
  }

  /* 01 — Safety Scorecard: one evidence card open at a time */
  $$('.s1-row').forEach(btn => btn.addEventListener('click', () => {
    const card = btn.closest('.s1-card');
    const willOpen = !card.classList.contains('open');
    $$('.s1-card').forEach(other => {
      if (other !== card) {
        other.classList.remove('open');
        const otherBtn = $('.s1-row', other);
        if (otherBtn) otherBtn.setAttribute('aria-expanded', 'false');
      }
    });
    card.classList.toggle('open', willOpen);
    btn.setAttribute('aria-expanded', String(willOpen));
  }));

  /* 02 — Split Proof: replay either side of the story in the terminal */
  const s2Body = $('#s2-term-body');
  const s2Title = $('#s2-term-title');
  const s2Badge = $('#s2-term-badge');
  const s2Line = $('#s2-scanline-text');
  const s2Buttons = $$('[data-s2-action]');
  const s2Final = s2Body.innerHTML;
  let s2Busy = false;
  const s2Render = lines => lines.map(line => '<span class="line">' + line + '</span>').join('');
  const s2Scripts = {
    search: {
      busyLabel: 'Searching…', busyTitle: 'ARTIFACT SCAN · RUNNING', busyBadge: 'READING', busyLine: 'SCANNING TRACES · READ-ONLY · ILLUSTRATIVE',
      busy: ['<span class="cmd">$ search-root --paths 42</span>', '<span class="dim">  reading known binary and property locations…</span>'],
      finalTitle: 'ARTIFACT SCAN · COMPLETE', finalBadge: 'NO MATCHES', finalLine: 'TRACE SCAN · NO MATCHES · ABSENCE IS NOT PROOF',
      final: ['<span class="cmd">$ search-root --paths 42</span>', '  su · magisk · busybox ........ <span class="ok">none</span>', '  manager properties ............ <span class="ok">none</span>', '  system mounts ................. <span class="ok">ro overlay</span>', '  SELinux ....................... <span class="ok">Enforcing</span>', '  verified boot ................. <span class="ok">green</span>', '  verdict ....................... <span class="ok">NO TRACES FOUND</span>', '  <span class="dim">scope: finite trace scan, not proof of cleanliness</span>']
    },
    verify: {
      busyLabel: 'Verifying…', busyTitle: 'LIVE PROOF · RUNNING', busyBadge: 'WAITING', busyLine: 'LIVE PROOF IN PROGRESS · BOUNDED CHILD · ILLUSTRATIVE',
      busy: ['<span class="cmd">$ verify-live-root --bounded</span>', '<span class="dim">  waiting for the native child…</span>', '<span class="dim">  reading durable session markers…</span>'],
      finalTitle: 'LAST PROOF · NATIVE SESSION', finalBadge: 'VERIFIED', finalLine: 'LAST PROOF · NATIVE SESSION VERIFIED · 32.7 s', final: null
    }
  };
  s2Buttons.forEach(btn => btn.addEventListener('click', () => {
    if (s2Busy) return;
    s2Busy = true;
    const action = btn.dataset.s2Action;
    const script = s2Scripts[action];
    const label = $('span', btn);
    const original = label.textContent;
    btn.classList.add('is-busy');
    label.textContent = script.busyLabel;
    s2Title.textContent = script.busyTitle;
    s2Badge.textContent = script.busyBadge;
    s2Line.textContent = script.busyLine;
    s2Body.innerHTML = s2Render(script.busy);
    window.setTimeout(() => {
      s2Title.textContent = script.finalTitle;
      s2Badge.textContent = script.finalBadge;
      s2Line.textContent = script.finalLine;
      s2Body.innerHTML = script.final ? s2Render(script.final) : s2Final;
      btn.classList.remove('is-busy');
      label.textContent = original;
      s2Busy = false;
    }, reduceMotion ? 60 : (action === 'search' ? 760 : 1120));
  }));

  /* 03 — Bloom Scan: replay the gauge and let rows resolve in sequence */
  const s3Ring = $('#s3-ring');
  const s3Count = $('#s3-count');
  const s3Pill = $('#s3-pill');
  const s3Stamp = $('#s3-stamp');
  const s3Rows = $$('#s3-list .s3-row');
  const s3ReplayButtons = $$('[data-s3-replay]');
  let s3Busy = false;
  function s3Replay() {
    if (s3Busy) return;
    s3Busy = true;
    s3ReplayButtons.forEach(b => { b.disabled = true; });
    s3Stamp.style.setProperty('--stamp', '0');
    s3Pill.textContent = 'SCANNING';
    s3Count.textContent = '0/9';
    s3Ring.style.setProperty('--p', '0%');
    s3Rows.forEach(row => {
      row.style.transition = 'opacity .22s';
      row.style.opacity = '.22';
      const result = $('.result', row);
      if (result) { result.style.transition = 'opacity .2s'; result.style.opacity = '0'; }
    });
    const duration = reduceMotion ? 0 : 1050;
    const started = performance.now();
    function frame(now) {
      const t = duration === 0 ? 1 : Math.min(1, (now - started) / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      s3Ring.style.setProperty('--p', (eased * 100).toFixed(1) + '%');
      s3Count.textContent = Math.min(9, Math.round(eased * 9)) + '/9';
      s3Rows.forEach((row, i) => {
        if (t >= (i + 1) / s3Rows.length) {
          row.style.opacity = '1';
          const result = $('.result', row);
          if (result) result.style.opacity = '1';
        }
      });
      if (t < 1) { window.requestAnimationFrame(frame); return; }
      s3Count.textContent = '9/9';
      s3Ring.style.setProperty('--p', '100%');
      s3Stamp.style.setProperty('--stamp', '1');
      s3Pill.textContent = 'SCAN COMPLETE';
      s3ReplayButtons.forEach(b => { b.disabled = false; });
      s3Busy = false;
    }
    window.requestAnimationFrame(frame);
  }
  s3ReplayButtons.forEach(b => b.addEventListener('click', s3Replay));

  /* 04 — Evidence Board: selecting a row updates the docked inspector */
  const s4Data = {
    boot: { index: 'HARDWARE / 01', title: 'Verified boot', desc: 'Boot-chain properties read green with a locked bootloader and dm-verity enforcing. This describes the start of the boot, not every later runtime change.', code: 'ro.boot.verifiedbootstate=green · device_state=locked', how: 'HOW · read-only boot properties', scope: 'SCOPE · BOOT START' },
    selinux: { index: 'HARDWARE / 02', title: 'SELinux policy', desc: 'Enforcing at scan time, so mandatory access control is active. RootMyPoco’s own native run may enter a permissive path only inside its verified child.', code: 'getenforce → Enforcing · no permissive marker', how: 'HOW · policy query', scope: 'SCOPE · AT SCAN TIME' },
    attest: { index: 'HARDWARE / 03', title: 'Hardware-backed key attestation', desc: 'A fresh AndroidKeyStore EC key signed our challenge. Chain and TEE extension verified; the hardware reports boot Verified and the device locked.', code: 'securityLevel=TEE · boot=Verified · locked=true', how: 'HOW · chain + TEE extension', scope: 'SCOPE · HARDWARE' },
    play: { index: 'EXTERNAL / 04', title: 'Play Integrity verdicts', desc: 'Not configured. No trusted server exists to verify Google’s signed response, nonce, package and timestamp, so this board shows no verdict at all.', code: 'state=NOT_CONFIGURED · request=null · verdicts=null', how: 'HOW · requires trusted backend', scope: 'SCOPE · NOT CHECKED OFFLINE' },
    session: { index: 'SESSION / 05', title: 'Native root session', desc: 'Our own bounded child returned uid 0, full effective capabilities and ROOT_APP_OK. That is temporary privilege for this run—not evidence of an intruder.', code: 'uid=0 · CapEff=0000003fffffffff · ROOT_APP_OK', how: 'HOW · native child proof', scope: 'SCOPE · THIS RUN ONLY' },
    actions: { index: 'SESSION / 06', title: 'Root-child actions', desc: 'Only allowlisted, read-only actions run inside the verified root child. Kernel identity, SELinux context and capability sets all returned expected output.', code: '3 of 3 returned · uname · context · capability sets', how: 'HOW · allowlist only', scope: 'SCOPE · NO ARBITRARY SHELL' },
    kernel: { index: 'SESSION / 07', title: 'Kernel identity', desc: 'uname reports 4.19.157-perf-g1f9b135a6fcc aarch64. The exact kernel is recorded as provenance for this session; it is neither scored safe nor unsafe.', code: 'Linux localhost 4.19.157-perf-g1f9b135a6fcc aarch64', how: 'HOW · uname -a in root child', scope: 'SCOPE · PROVENANCE ONLY' },
    su: { index: 'ARTIFACTS / 08', title: 'su binaries', desc: 'No su, Magisk or BusyBox binary matched across 42 known paths. Absence is a useful clue, but a renamed or hidden binary could evade a finite search.', code: 'paths=42 · matches=0 · result=CLEAR', how: 'HOW · PATH + known locations', scope: 'SCOPE · ABSENCE IS NOT PROOF' },
    props: { index: 'ARTIFACTS / 09', title: 'Root-manager properties', desc: 'No expected root-manager or dangerous build property matched. Restricted property reads are reported separately from results that were actually checked clean.', code: 'ro.build.type=user · ro.debuggable=0 · matches=0', how: 'HOW · property allowlist', scope: 'SCOPE · RESTRICTED READS SEPARATE' },
    mounts: { index: 'ARTIFACTS / 10', title: 'System mounts', desc: 'No unexpected read-write mount appeared on protected system paths. A read-only overlay is expected for RootMyPoco and is not counted as tampering.', code: 'overlay · read-only · protected paths rw=0', how: 'HOW · parse mountinfo', scope: 'SCOPE · READ-ONLY OVERLAY ALLOWED' }
  };
  const s4Inspector = $('#s4-inspect');
  const s4Rows = $$('[data-s4]');
  s4Rows.forEach(row => row.addEventListener('click', () => {
    const item = s4Data[row.dataset.s4];
    if (!item) return;
    s4Rows.forEach(r => { r.classList.toggle('is-selected', r === row); r.setAttribute('aria-pressed', String(r === row)); });
    $('#s4-i-index').textContent = item.index;
    $('#s4-i-title').textContent = item.title;
    $('#s4-i-desc').textContent = item.desc;
    $('#s4-i-code').textContent = item.code;
    $('#s4-i-how').textContent = item.how;
    $('#s4-i-scope').textContent = item.scope;
    s4Inspector.classList.remove('swap');
    void s4Inspector.offsetWidth;
    s4Inspector.classList.add('swap');
  }));

  /* 05 — Integrity Passport: source tabs and a read-only raw record sheet */
  const s5Phone = $('#s5-phone');
  const s5Tabs = $$('[data-s5-tab]', s5Phone);
  const s5PrimaryLabel = $('#s5-primary-label');
  const s5Modal = $('#s5-modal');
  const s5Json = $('#s5-json');
  const s5Copy = $('#s5-copy');
  const s5CopyState = $('#s5-copystate');
  let s5CopyTimer = null;
  let s5PrimaryTimer = null;
  let s5LastFocus = null;
  const s5Records = {
    local: {
      kind: 'ON-DEVICE', title: 'On-device evidence', sub: 'Signed by hardware, read locally.', action: 'Re-run on-device check',
      json: JSON.stringify({
        record: 'RootMyPoco Integrity Passport', illustrative_preview: true, live_device_data: false, source: 'on-device', network_used: false,
        on_device: {
          hardware_key_attestation: { security_level: 'TEE', chain_signatures: 'verified', challenge_bound: true, verified_boot: 'Verified', device_locked: true },
          verified_boot: { state: 'green', bootloader: 'locked', dm_verity: 'enforcing' },
          temporary_root_session: { state: 'VERIFIED', scope: 'this run only', uid: 0, cap_eff: '0000003fffffffff', marker: 'ROOT_APP_OK' }
        },
        google_play: { state: 'NOT_CONFIGURED', verdicts: null }
      }, null, 2)
    },
    play: {
      kind: 'GOOGLE PLAY', title: 'Google Play Integrity', sub: 'Verdicts that require a trusted server.', action: 'Server setup required',
      json: JSON.stringify({
        record: 'RootMyPoco Integrity Passport', illustrative_preview: true, live_device_data: false, source: 'Google Play Integrity', network_used: false,
        state: 'NOT_CONFIGURED', token_requested: false, verdicts: null, request: null, reason: 'No trusted backend configured.'
      }, null, 2)
    }
  };
  function s5Select(view) {
    if (!s5Records[view]) return;
    s5Phone.dataset.view = view;
    s5Tabs.forEach(tab => {
      const on = tab.dataset.s5Tab === view;
      tab.classList.toggle('on', on);
      tab.setAttribute('aria-selected', String(on));
    });
    const rec = s5Records[view];
    $('#s5-doc-title').textContent = rec.title;
    $('#s5-doc-sub').textContent = rec.sub;
    window.clearTimeout(s5PrimaryTimer);
    s5PrimaryLabel.textContent = rec.action;
  }
  s5Tabs.forEach(tab => tab.addEventListener('click', () => s5Select(tab.dataset.s5Tab)));
  function s5ResetCopy() {
    window.clearTimeout(s5CopyTimer);
    s5Copy.textContent = 'Copy JSON';
    s5Copy.classList.remove('is-done');
    s5CopyState.textContent = 'Read-only preview';
  }
  function s5OpenRaw() {
    const rec = s5Records[s5Phone.dataset.view];
    s5LastFocus = document.activeElement;
    $('#s5-modal-kind').textContent = rec.kind;
    s5Json.textContent = rec.json;
    s5ResetCopy();
    s5Modal.classList.add('is-open');
    s5Modal.setAttribute('aria-hidden', 'false');
    $('#s5-close').focus();
  }
  function s5CloseRaw() {
    s5Modal.classList.remove('is-open');
    s5Modal.setAttribute('aria-hidden', 'true');
    if (s5LastFocus && typeof s5LastFocus.focus === 'function') s5LastFocus.focus();
  }
  $$('[data-s5-raw], [data-s5-row]', s5Phone).forEach(el => el.addEventListener('click', s5OpenRaw));
  $('#s5-close').addEventListener('click', s5CloseRaw);
  s5Modal.addEventListener('click', event => { if (event.target === s5Modal) s5CloseRaw(); });
  document.addEventListener('keydown', event => { if (event.key === 'Escape' && s5Modal.classList.contains('is-open')) s5CloseRaw(); });
  s5Copy.addEventListener('click', async () => {
    const ok = await copyText(s5Json.textContent);
    s5Copy.textContent = ok ? 'Copied ✓' : 'Select & copy';
    s5Copy.classList.toggle('is-done', ok);
    s5CopyState.textContent = ok ? 'Copied to clipboard' : 'Clipboard unavailable here';
    window.clearTimeout(s5CopyTimer);
    s5CopyTimer = window.setTimeout(s5ResetCopy, 1800);
  });
  $('#s5-primary').addEventListener('click', () => {
    if (s5Phone.dataset.view === 'play') { s5OpenRaw(); return; }
    if (s5PrimaryTimer) return;
    const original = s5Records.local.action;
    s5PrimaryLabel.textContent = 'Illustrative preview only';
    s5PrimaryTimer = window.setTimeout(() => { s5PrimaryLabel.textContent = original; s5PrimaryTimer = null; }, 1250);
  });

  /* 06 — Field Notes: replay the dossier so evidence arrives in order */
  const s6Events = $$('#s6-timeline .s6-event');
  const s6Seal = $('#s6-seal');
  const s6ReplayBtn = $('#s6-replay');
  const s6ReplayLabel = $('#s6-replay-label');
  let s6Busy = false;
  const wait = ms => new Promise(resolve => window.setTimeout(resolve, ms));
  s6ReplayBtn.addEventListener('click', async () => {
    if (s6Busy) return;
    s6Busy = true;
    s6ReplayBtn.disabled = true;
    s6ReplayBtn.classList.add('is-busy');
    s6ReplayLabel.textContent = 'Replaying…';
    s6Seal.classList.add('is-hidden');
    s6Events.forEach(event => event.classList.add('is-hidden'));
    await wait(reduceMotion ? 0 : 300);
    for (const event of s6Events) {
      event.classList.remove('is-hidden');
      await wait(reduceMotion ? 0 : 335);
    }
    s6Seal.classList.remove('is-hidden');
    await wait(reduceMotion ? 0 : 260);
    s6ReplayLabel.textContent = 'Replay run';
    s6ReplayBtn.classList.remove('is-busy');
    s6ReplayBtn.disabled = false;
    s6Busy = false;
  });
  const s6CopyBtn = $('#s6-copy');
  let s6CopyTimer = null;
  s6CopyBtn.addEventListener('click', async () => {
    const ok = await copyText($('#s6-raw').textContent);
    s6CopyBtn.textContent = ok ? 'Copied ✓' : 'Select & copy';
    s6CopyBtn.classList.toggle('is-done', ok);
    window.clearTimeout(s6CopyTimer);
    s6CopyTimer = window.setTimeout(() => { s6CopyBtn.textContent = 'Copy trace'; s6CopyBtn.classList.remove('is-done'); }, 1800);
  });
})();
