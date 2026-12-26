/* RootMyPoco applied M3 Bloom preview — original dependency-free interactions. No network, no device access. */
(function () {
  'use strict';
  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
  const reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  async function copyText(text) {
    try {
      if (navigator.clipboard && window.isSecureContext) { await navigator.clipboard.writeText(text); return true; }
    } catch (err) { /* use the local selection fallback */ }
    try {
      const area = document.createElement('textarea');
      area.value = text; area.setAttribute('readonly', ''); area.style.cssText = 'position:fixed;left:-9999px;top:0;opacity:0';
      document.body.appendChild(area); area.select(); const ok = document.execCommand('copy'); area.remove(); return ok;
    } catch (err) { return false; }
  }

  /* Bottom dock: same five destinations and order as AppScreen.BottomDestinations in alpha10. */
  const dockIcons = {
    home: '<path d="M3 10.8 12 3l9 7.8"/><path d="M5.2 9.6V21h5v-6h3.6v6h5V9.6"/>',
    live: '<path d="M13 2 4.5 13.5h6L9.8 22l9-12h-6.2L13 2Z"/>',
    checks: '<circle cx="12" cy="12" r="9"/><path d="m8 12.2 2.6 2.6 5.5-5.7"/>',
    history: '<path d="M3.5 12a8.5 8.5 0 1 0 2.8-6.3L3 8.3"/><path d="M3 3.8v4.5h4.5"/><path d="M12 7.5V12l3 1.8"/>',
    settings: '<path fill="currentColor" stroke="none" d="M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32c-.12-.22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94L14.4 2.81c-.04-.24-.24-.41-.48-.41h-3.84c-.24 0-.43.17-.47.41L9.25 5.35c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58c-.18.14-.23.41-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z"/>'
  };
  const destinations = [['home', 'Home'], ['live', 'Live'], ['checks', 'Checks'], ['history', 'History'], ['settings', 'Settings']];
  $$('.dock').forEach(dock => {
    dock.innerHTML = destinations.map(([id, label]) => '<button type="button" class="' + (dock.dataset.active === id ? 'on' : '') + '" data-goto="screen-' + id + '"' + (dock.dataset.active === id ? ' aria-current="page"' : '') + ' aria-label="' + label + ' tab"><svg viewBox="0 0 24 24" aria-hidden="true">' + dockIcons[id] + '</svg><span>' + label + '</span></button>').join('');
  });

  const navButtons = $$('.applied-nav button');
  function goTo(id) {
    const target = document.getElementById(id);
    if (!target) return;
    navButtons.forEach(b => b.classList.toggle('is-active', b.dataset.goto === id));
    target.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'start' });
  }
  $$('[data-goto]').forEach(el => el.addEventListener('click', () => goTo(el.dataset.goto)));
  $$('.backbtn').forEach(el => el.addEventListener('click', () => goTo('screen-home')));
  if ('IntersectionObserver' in window) {
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => { if (entry.isIntersecting) navButtons.forEach(b => b.classList.toggle('is-active', b.dataset.goto === entry.target.id)); });
    }, { rootMargin: '-10% 0px -68% 0px', threshold: 0 });
    $$('.screen-row').forEach(row => observer.observe(row));
  }

  /* Existing M3 Bloom DARK / SYSTEM / LIGHT behaviour, applied to every preview screen at once. */
  const lightMedia = window.matchMedia ? window.matchMedia('(prefers-color-scheme: light)') : null;
  let themeChoice = 'dark';
  function resolvedTheme() { return themeChoice === 'system' ? (lightMedia && lightMedia.matches ? 'light' : 'dark') : themeChoice; }
  function applyTheme(choice) {
    themeChoice = choice;
    const resolved = resolvedTheme();
    document.documentElement.dataset.theme = resolved;
    $$('[data-theme-set]').forEach(btn => btn.classList.toggle('on', btn.dataset.themeSet === resolved));
    $$('[data-theme-choice]').forEach(btn => btn.classList.toggle('on', btn.dataset.themeChoice === choice));
    const note = $('#appearance-note');
    if (note) note.textContent = 'M3 Bloom · ' + (resolved === 'dark' ? 'deep tonal dark' : 'expressive pastel light') + ' · saved on this device. SYSTEM follows Android’s appearance.';
  }
  $$('[data-theme-set]').forEach(btn => btn.addEventListener('click', () => applyTheme(btn.dataset.themeSet)));
  $$('[data-theme-choice]').forEach(btn => btn.addEventListener('click', () => applyTheme(btn.dataset.themeChoice)));
  if (lightMedia) {
    const onSchemeChange = () => { if (themeChoice === 'system') applyTheme('system'); };
    if (lightMedia.addEventListener) lightMedia.addEventListener('change', onSchemeChange); else if (lightMedia.addListener) lightMedia.addListener(onSchemeChange);
  }
  applyTheme('dark');

  /* Checks: every tonal row is an evidence accordion; multiple rows may be open for comparison. */
  $$('.check-card .check-head').forEach(btn => btn.addEventListener('click', () => {
    const card = btn.closest('.check-card');
    const open = !card.classList.contains('open');
    card.classList.toggle('open', open);
    btn.setAttribute('aria-expanded', String(open));
  }));

  /* Copy buttons in the terminal cards. */
  $$('[data-copy-target]').forEach(btn => {
    let resetTimer = null;
    btn.addEventListener('click', async () => {
      const source = document.getElementById(btn.dataset.copyTarget);
      if (!source) return;
      const original = btn.dataset.copyLabel || btn.textContent.trim();
      const ok = await copyText(source.textContent);
      btn.textContent = ok ? 'Copied ✓' : 'Select & copy';
      btn.classList.toggle('is-done', ok);
      window.clearTimeout(resetTimer);
      resetTimer = window.setTimeout(() => { btn.textContent = original; btn.classList.remove('is-done'); }, 1800);
    });
  });

  /* History: selecting an earlier run updates the durable-trace panel, as the real screen does. */
  const historyTrace = $('#history-trace');
  const historyTitle = $('#history-trace-title');
  const historyStatus = $('#history-trace-status');
  if (historyTrace && historyTitle && historyStatus) {
    const historyRuns = {
      '1': { title: 'DURABLE TRACE · RUN 01', status: '✓ VERIFIED', review: false, html: historyTrace.innerHTML },
      '2': { title: 'DURABLE TRACE · RUN 02', status: 'REVIEW', review: true, html: '<span class="warm">[auto] starting temporary session</span>\n<span class="dim">[leak] sampling kernel stack evidence…</span>\n<span class="warm">[!] run stopped before verified root</span>\n<span class="dim">No root evidence was accepted for this attempt.</span>\n<span class="warm">--- DURABLE TRACE ---</span>\nauto-start · auto-preflight-ok · leak-start\ntrial-incomplete\n<span class="warm">NATIVE_RC=20</span>' },
      '3': { title: 'DURABLE TRACE · RUN 03', status: '✓ VERIFIED', review: false, html: '<span class="cyan">[session-cmd] id</span>\nuid=0(root) gid=0(root) groups=0(root) context=u:r:kernel:s0\n<span class="cyan">[session-cmd] grep Cap /proc/self/status</span>\nCapPrm · CapEff · CapBnd: 0000003fffffffff\n<span class="cyan">[session-cmd] echo ROOT_APP_OK</span>\n<span class="ok">ROOT_APP_OK</span>\n<span class="cyan">[session-exit] status=0x0</span>\n<span class="warm">--- DURABLE TRACE ---</span>\nauto-start · auto-preflight-ok · auto-stage1-ok\nroot-cred-pair-active · session-ready · session-shutdown\n<span class="ok">AUTO_RC=0 · NATIVE_RC=0</span>' }
    };
    $$('[data-history-run]').forEach(row => row.addEventListener('click', () => {
      const run = historyRuns[row.dataset.historyRun];
      if (!run) return;
      $$('[data-history-run]').forEach(r => r.classList.toggle('active', r === row));
      historyTitle.textContent = run.title;
      historyStatus.textContent = run.status;
      historyStatus.classList.toggle('review', run.review);
      historyTrace.innerHTML = run.html;
    }));
  }

  /* Settings: existing polling A/B switch. */
  const pollingBtn = $('#polling-toggle');
  if (pollingBtn) {
    const detail = $('#polling-detail');
    pollingBtn.addEventListener('click', () => {
      const on = pollingBtn.getAttribute('aria-pressed') !== 'true';
      pollingBtn.setAttribute('aria-pressed', String(on));
      $('.bloom-toggle', pollingBtn).classList.toggle('on', on);
      $('.bloom-toggle', pollingBtn).classList.toggle('off', !on);
      detail.textContent = on ? 'ON · durable trace polled while a run is active' : 'OFF · final trace only · for reliability A/B comparison';
    });
  }

  /* Integrity · current not-configured state vs clearly labelled future-backend preview. */
  const integrityDevice = $('#device-integrity');
  const playPreviewButtons = $$('[data-play-preview]');
  const integrityHint = $('#integrity-demo-hint');
  const previewHints = {
    'not-configured': '<b>Current build:</b> honest not-configured state. No INTERNET permission, no Play verdict requested.',
    'configured': '<b>Illustrative future state:</b> server-normalized result with ✓ / × rows, SPIC-style groups and raw-response dialog. Not a real Google response.'
  };
  playPreviewButtons.forEach(btn => btn.addEventListener('click', () => {
    const state = btn.dataset.playPreview;
    integrityDevice.dataset.playState = state;
    playPreviewButtons.forEach(b => b.classList.toggle('on', b === btn));
    integrityHint.innerHTML = previewHints[state] || previewHints['not-configured'];
  }));
  const piModal = $('#pi-raw-modal');
  const piJson = $('#pi-json');
  const piCopy = $('#pi-copy');
  const piCopyState = $('#pi-copy-state');
  const piRecord = {
    record: 'RootMyPoco Play Integrity preview',
    illustrative_preview: true,
    live_google_response: false,
    source: 'future trusted backend · normalized verdict',
    verified_by_backend: { signature: true, nonce: true, request_hash: true, timestamp: true },
    verdicts: {
      deviceRecognition: ['MEETS_DEVICE_INTEGRITY', 'MEETS_BASIC_INTEGRITY'],
      strongIntegrity: 'FAIL',
      appRecognition: 'PLAY_RECOGNIZED',
      appLicensing: 'LICENSED'
    },
    requestDetails: { packageName: 'com.rootmypoco.munch', noncePreview: 'b7f3…c91a' }
  };
  let piCopyTimer = null;
  function resetPiCopy() { window.clearTimeout(piCopyTimer); piCopy.textContent = 'Copy JSON'; piCopy.classList.remove('is-done'); piCopyState.textContent = 'Read-only preview'; }
  function openPiRaw() { piJson.textContent = JSON.stringify(piRecord, null, 2); resetPiCopy(); piModal.classList.add('is-open'); piModal.setAttribute('aria-hidden', 'false'); }
  function closePiRaw() { piModal.classList.remove('is-open'); piModal.setAttribute('aria-hidden', 'true'); }
  const piRawBtn = $('[data-pi-raw]'); if (piRawBtn) piRawBtn.addEventListener('click', openPiRaw);
  if (piModal) {
    $('#pi-close').addEventListener('click', closePiRaw);
    piModal.addEventListener('click', event => { if (event.target === piModal) closePiRaw(); });
    document.addEventListener('keydown', event => { if (event.key === 'Escape' && piModal.classList.contains('is-open')) closePiRaw(); });
    piCopy.addEventListener('click', async () => {
      const ok = await copyText(piJson.textContent);
      piCopy.textContent = ok ? 'Copied ✓' : 'Select & copy';
      piCopy.classList.toggle('is-done', ok);
      piCopyState.textContent = ok ? 'Copied to clipboard' : 'Clipboard unavailable here';
      window.clearTimeout(piCopyTimer);
      piCopyTimer = window.setTimeout(resetPiCopy, 1800);
    });
  }

})();
