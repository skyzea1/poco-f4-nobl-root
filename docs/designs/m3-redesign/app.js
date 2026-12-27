(() => {
  'use strict';

  const DESTINATIONS = [
    { id: 'session', label: 'Session', title: 'RootMyPoco', icon: '⚡' },
    { id: 'diagnostics', label: 'Checks', title: 'Diagnostics', icon: '✓' },
    { id: 'history', label: 'History', title: 'Run history', icon: '◷' },
    { id: 'settings', label: 'Settings', title: 'Settings', icon: '⚙' },
  ];

  const OPTIONAL_ACTIONS = [
    { id: 'kernel', label: 'Kernel identity', description: 'uname -a inside the root child', command: 'uname -a', output: 'Linux localhost 4.19.157-perf-g1f9b135a6fcc #1 SMP PREEMPT aarch64' },
    { id: 'context', label: 'SELinux context', description: 'Read /proc/self/attr/current as root', command: 'cat /proc/self/attr/current', output: 'u:r:kernel:s0' },
    { id: 'caps', label: 'Capability sets', description: 'Show all Cap* fields from /proc/self/status', command: 'grep Cap /proc/self/status', output: 'CapPrm · CapEff · CapBnd = 0000003fffffffff' },
    { id: 'limits', label: 'Resource limits', description: 'Read ulimit values of the root child', command: 'ulimit -a', output: 'open files (-n) 32768 · max user processes (-u) 28910' },
    { id: 'mounts', label: 'Mount view', description: 'First 12 lines of /proc/mounts seen by root', command: 'head -n 12 /proc/mounts', output: '/dev/block/dm-0 / ext4 ro,seclabel,relatime 0 0' },
  ];

  const OFFLINE_CHECKS = [
    { id: 'identity', title: 'Bridge identity · Shizuku shell', tone: 'info', detail: 'uid=2000(shell) gid=2000(shell) · u:r:shell:s0 — normal ADB-shell identity.', observed: 'uid=2000(shell) gid=2000(shell) context=u:r:shell:s0', how: 'id executed inside the read-only Shizuku shell before any root child exists.', scope: 'Informational context only. RootMyPoco root lives only inside its verified native child.', raw: 'uid=2000(shell) gid=2000(shell) context=u:r:shell:s0', tags: ['INFO', 'BRIDGE CONTEXT', 'SNAPSHOT'] },
    { id: 'selinux', title: 'SELinux mode', tone: 'good', detail: 'Enforcing.', observed: 'Enforcing.', how: 'Read-only getenforce query through the Shizuku shell.', scope: 'Permissive alone is not proof of persistent root. Stage 1 can make SELinux permissive temporarily inside a run.', raw: 'getenforce -> Enforcing', tags: ['CLEAR', 'AT SCAN TIME', 'POLICY STATE'] },
    { id: 'artifacts', title: 'su binaries and root-manager directories', tone: 'good', detail: 'None found in the checked common paths.', observed: '0 of 9 tested paths exist in the shell snapshot.', how: 'Read-only existence tests on nine fixed paths (/system/bin/su, /data/adb/magisk, /data/adb/ksu, etc.).', scope: 'Finite path list. Absence is a useful clue, not proof.', raw: 'paths_checked=9 · matches=0', tags: ['CLEAR', 'FINITE SEARCH', 'NO su FOUND'] },
    { id: 'properties', title: 'Root-manager properties', tone: 'good', detail: 'No Magisk, KernelSU or APatch properties in the getprop snapshot.', observed: 'No property line matched Magisk, KernelSU, KSU or APatch names.', how: 'A getprop snapshot filtered with grep -Ei "magisk|kernelsu|ksu|apatch".', scope: 'Property snapshot only.', raw: 'matches=0 · source=getprop snapshot', tags: ['CLEAR', 'HEURISTIC', 'SNAPSHOT'] },
    { id: 'mounts', title: 'System, vendor and verified mounts', tone: 'good', detail: 'Checked mounts report read-only operation; no writable overlay in this snapshot.', observed: 'Checked mounts report read-only operation.', how: 'mount output filtered to protected system, vendor, product, system_ext, odm or boot paths.', scope: 'A read-only overlay is expected and is not counted as tampering.', raw: 'writable_or_tmpfs_matches=0 · read-only paths=6', tags: ['CLEAR', 'READ-ONLY', 'OWN OVERLAY EXPECTED'] },
    { id: 'verified-boot', title: 'Verified-boot signals', tone: 'good', detail: 'verifiedBootState=green · deviceState=locked · flash.locked=1 · veritymode=enforcing.', observed: 'verifiedBootState=green · deviceState=locked · flash.locked=1 · veritymode=enforcing.', how: 'Read-only getprop queries through the Shizuku shell.', scope: 'Platform-reported boot properties, not a cryptographic attestation chain.', raw: 'ro.boot.verifiedbootstate=green · ro.boot.vbmeta.device_state=locked · ro.boot.veritymode=enforcing', tags: ['CLEAR', 'BOOT START', 'NOT ATTESTATION'] },
    { id: 'temporary-session', title: 'Temporary RootMyPoco session vs persistent root', tone: 'good', detail: 'Durable trace records the RootMyPoco memory-only chain, cleanup and shutdown.', observed: 'Durable trace records auto-stage1-ok, generic-cleanup-ok, session-shutdown and AUTO_RC=0.', how: 'Read-only tail of the last 48 lines of /data/local/tmp/gl12.log through the Shizuku shell.', scope: 'Expected RootMyPoco evidence scoped to this boot and run. Reboot removes the session.', raw: 'auto-stage1-ok · generic-cleanup-ok · session-shutdown · AUTO_RC=0', tags: ['CLEAR', 'OUR ROOT', 'THIS RUN ONLY', 'EXPECTED'] },
  ];

  const SAMPLE_RUNS = [
    {
      id: 3, timestamp: 'Dec 27 · 08:14:21', duration: '26.9 s', verified: true, title: 'Root session verified', nativeRc: 0, version: '0.4.0-alpha.4', payload: '2a934e5 · 63.4 KB',
      explanation: 'uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0',
      log: 'auto-start\nauto-preflight-ok\nleak-start\nw-stack-votes=3412/3450 n=3450\nauto-stage1-ok\nsession-ready\n[session-cmd] id\nuid=0(root) gid=0(root) groups=0(root)\nUid:\t0\t0\t0\t0\nGid:\t0\t0\t0\t0\nCapEff:\t0000003fffffffff\nROOT_APP_OK\n[session-cmd] uname -a\nLinux localhost 4.19.157-perf-g1f9b135a6fcc #1 SMP PREEMPT aarch64\ngeneric-cleanup-ok\nsession-shutdown\nNATIVE_RC=0',
    },
    {
      id: 2, timestamp: 'Dec 26 · 23:04:11', duration: '14.2 s', verified: false, title: 'Not verified · weak sample refused', nativeRc: null, version: '0.3.0-alpha.11', payload: '2a934e5 · 63.4 KB',
      explanation: 'Reliability gate refused trigger before any kernel write (860/879 n=879). Parked worker terminated by controller watchdog; SELinux remained Enforcing.',
      log: 'auto-start\nauto-preflight-ok\nleak-start\nw-stack-votes=860/879 n=879\nw-stack-weak-fail-closed\nw-weak-spin-abort\nCONTROLLER_ABORT=Native weak-sample reliability gate parked its worker before any kernel write.',
    },
    {
      id: 1, timestamp: 'Dec 26 · 17:49:21', duration: '32.7 s', verified: true, title: 'Root session verified', nativeRc: 0, version: '0.3.0-alpha.9', payload: '2a934e5 · 63.4 KB',
      explanation: 'uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0',
      log: 'auto-start\nauto-preflight-ok\nauto-stage1-ok\nsession-ready\nuid=0(root) gid=0(root)\nROOT_APP_OK\ngeneric-cleanup-ok\nsession-shutdown\nNATIVE_RC=0',
    },
  ];

  const RAW_ATTESTATION = JSON.stringify({
    record: 'RootMyPoco local attestation',
    source: 'AndroidKeyStore + shell boot properties',
    available: true,
    security_level: 'TEE',
    keymaster_security_level: 'TEE',
    chain_signatures_valid: true,
    chain_length: 4,
    challenge_bound: true,
    hardware_backed: true,
    boot_state: 'Verified',
    device_locked: true,
    bootloader: 'locked',
    verified_boot: 'green',
    dm_verity: 'enforcing',
    tee_backend: 'TEE',
    play_integrity: 'NOT_CONFIGURED',
  }, null, 2);

  const TIMELINE_STEPS = [
    { key: 'preflight', title: 'Preflight', detail: 'Kernel, shell uid and Enforcing boot accepted', ownPath: false },
    { key: 'leak', title: 'Memory leak', detail: 'Stack votes sampled · 3412/3450 n=3450', ownPath: false },
    { key: 'stage1', title: 'Stage 1 · SELinux', detail: 'Permissive write acknowledged by the orchestrator', ownPath: true },
    { key: 'stage3', title: 'Stage 3 · credentials', detail: 'Credential write reached session-ready', ownPath: false },
    { key: 'repair', title: 'Repair & cleanup', detail: 'Clean gid, generic cleanup and shutdown logged', ownPath: false },
    { key: 'verified', title: 'Verified', detail: 'uid 0, clean gid, full caps and ROOT_APP_OK', ownPath: false },
  ];

  const state = {
    destination: 'session',
    diagnosticsTab: 'checks',
    themeMode: window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark',
    dynamicColor: true,
    pollingEnabled: true,
    railCollapsed: false,
    sessionVerified: true,
    selectedActions: new Set(['kernel', 'context', 'caps', 'limits', 'mounts']),
    expandedChecks: new Set(['temporary-session']),
    rawAttestationOpen: true,
    runs: SAMPLE_RUNS.slice(),
    selectedRunId: 3,
    searchOpen: false,
    searchQuery: '',
    modal: null,
  };

  const urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get('theme') === 'light' || urlParams.get('theme') === 'dark') {
    state.themeMode = urlParams.get('theme');
  }
  if (urlParams.get('dest') && DESTINATIONS.some(d => d.id === urlParams.get('dest'))) {
    state.destination = urlParams.get('dest');
  }
  if (urlParams.get('tab') === 'integrity' || urlParams.get('tab') === 'checks') {
    state.diagnosticsTab = urlParams.get('tab');
  }

  let snackbarTimer = null;
  function showSnackbar(msg) {
    const el = document.getElementById('snackbar');
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(snackbarTimer);
    snackbarTimer = setTimeout(() => { el.hidden = true; }, 2600);
  }

  function applyTheme() {
    const resolved = state.themeMode === 'system'
      ? (window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')
      : state.themeMode;
    document.documentElement.setAttribute('data-theme', resolved);
  }

  function esc(str) {
    return String(str).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function renderNav() {
    const rail = document.getElementById('nav-rail');
    rail.classList.toggle('is-collapsed', state.railCollapsed);

    const railNav = document.getElementById('rail-nav');
    railNav.innerHTML = DESTINATIONS.map(d => {
      const current = d.id === state.destination ? ' aria-current="page"' : '';
      const dot = d.id === 'session' && state.sessionVerified ? '<span class="m3-badge-dot" aria-label="Session active"></span>' : '';
      return `<button class="m3-rail-item" type="button" data-nav="${d.id}"${current}>
        <span class="m3-nav-icon" aria-hidden="true">${d.icon}${dot}</span>
        <span>${d.label}</span>
      </button>`;
    }).join('');

    const bottomNav = document.getElementById('bottom-nav');
    bottomNav.innerHTML = DESTINATIONS.map(d => {
      const current = d.id === state.destination ? ' aria-current="page"' : '';
      const dot = d.id === 'session' && state.sessionVerified ? '<span class="m3-badge-dot" aria-label="Session active"></span>' : '';
      return `<button class="m3-bottom-item" type="button" data-nav="${d.id}"${current}>
        <span class="m3-bottom-pill" aria-hidden="true">${d.icon}${dot}</span>
        <span>${d.label}</span>
      </button>`;
    }).join('');

    document.querySelectorAll('[data-nav]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.destination = btn.getAttribute('data-nav');
        state.searchOpen = false;
        state.searchQuery = '';
        renderAll();
      });
    });

    // Update canonical FAB across rail and compact slots
    const fabLabel = state.sessionVerified ? 'Reboot' : 'Run root';
    const fabIcon = state.sessionVerified ? '↻' : '▶';
    document.querySelectorAll('[data-canonical-fab]').forEach(btn => {
      btn.classList.toggle('is-reboot', state.sessionVerified);
      btn.querySelector('.m3-fab-icon').textContent = fabIcon;
      btn.querySelector('.m3-fab-label').textContent = fabLabel;
    });
    document.getElementById('compact-fab').hidden = state.destination === 'settings';
  }

  function renderTopBar() {
    const dest = DESTINATIONS.find(d => d.id === state.destination);
    const titleEl = document.getElementById('top-bar-title');
    const searchBar = document.getElementById('global-search-bar');
    const actionsEl = document.getElementById('top-bar-actions');
    const refreshBtn = document.getElementById('refresh-diag-btn');
    const chipEl = document.getElementById('device-status-chip');
    const searchInput = document.getElementById('global-search-input');
    const clearBtn = document.getElementById('search-clear-btn');

    titleEl.textContent = dest.title;
    titleEl.hidden = state.searchOpen;
    actionsEl.hidden = state.searchOpen;
    searchBar.hidden = !state.searchOpen;
    refreshBtn.hidden = state.destination !== 'diagnostics';
    chipEl.textContent = state.sessionVerified ? 'Root active' : 'munch · Ready';
    if (searchInput.value !== state.searchQuery) searchInput.value = state.searchQuery;
    clearBtn.hidden = !state.searchQuery;

    renderSearchResults();
  }

  function computeSearchHits(query) {
    const q = query.trim().toLowerCase();
    if (!q) return [];
    const hits = [];
    OPTIONAL_ACTIONS.forEach(a => {
      if ((a.label + a.description + a.command).toLowerCase().includes(q)) {
        hits.push({ title: a.label, subtitle: `Root-session action · ${a.command}`, dest: 'session' });
      }
    });
    OFFLINE_CHECKS.forEach(c => {
      if ((c.title + c.detail + c.raw).toLowerCase().includes(q)) {
        hits.push({ title: c.title, subtitle: `Offline check · ${c.detail}`, dest: 'diagnostics', tab: 'checks' });
      }
    });
    [
      { title: 'Hardware key attestation', subtitle: 'AndroidKeyStore TEE certificate chain & RootOfTrust' },
      { title: 'Play Integrity', subtitle: 'Server required · Not configured · 4 unchecked tiers' },
      { title: 'Raw attestation record', subtitle: 'Derived local JSON hardware & boot snapshot' },
    ].forEach(item => {
      if ((item.title + item.subtitle).toLowerCase().includes(q)) {
        hits.push({ ...item, dest: 'diagnostics', tab: 'integrity' });
      }
    });
    state.runs.forEach(r => {
      if ((r.title + r.explanation + r.log).toLowerCase().includes(q)) {
        hits.push({ title: r.title, subtitle: `Saved run · ${r.version} · ${r.timestamp}`, dest: 'history', runId: r.id });
      }
    });
    if ('appearance dynamic color theme dark light polling payload'.includes(q) || q.includes('theme') || q.includes('poll')) {
      hits.push({ title: 'Appearance & Dynamic Color', subtitle: 'System, Light, Dark themes and live polling toggle', dest: 'settings' });
    }
    return hits.slice(0, 10);
  }

  function renderSearchResults() {
    const container = document.getElementById('search-results');
    if (!state.searchOpen || !state.searchQuery.trim()) {
      container.hidden = true;
      container.innerHTML = '';
      return;
    }
    const hits = computeSearchHits(state.searchQuery);
    container.hidden = false;
    if (!hits.length) {
      container.innerHTML = `<p class="m3-body-muted">No matches for "${esc(state.searchQuery)}"</p>`;
      return;
    }
    container.innerHTML = hits.map((h, i) => `
      <button class="m3-search-hit" type="button" data-search-hit="${i}">
        <div>
          <div class="m3-title-sm">${esc(h.title)}</div>
          <div class="m3-body-muted">${esc(h.subtitle)}</div>
        </div>
        <span class="m3-pill m3-pill-info">${esc(h.dest)}</span>
      </button>
    `).join('');
    container.querySelectorAll('[data-search-hit]').forEach(btn => {
      btn.addEventListener('click', () => {
        const hit = hits[Number(btn.getAttribute('data-search-hit'))];
        state.destination = hit.dest;
        if (hit.tab) state.diagnosticsTab = hit.tab;
        if (hit.runId) state.selectedRunId = hit.runId;
        state.searchOpen = false;
        state.searchQuery = '';
        renderAll();
      });
    });
  }

  function renderSession() {
    const goodCount = OFFLINE_CHECKS.filter(c => c.tone === 'good').length;
    const latestRun = state.runs[0];
    const heroClass = state.sessionVerified ? 'is-verified' : '';

    const actionsHtml = !state.sessionVerified
      ? `<div class="m3-card">
          <div class="m3-eyebrow">Root-session actions</div>
          <p class="m3-body-muted">Allowlisted read-only diagnostics sent to the verified root child during the next run. No arbitrary command text.</p>
          <div class="m3-list">
            ${OPTIONAL_ACTIONS.map(a => {
              const checked = state.selectedActions.has(a.id);
              return `<label class="m3-list-item" style="cursor:pointer">
                <input type="checkbox" data-toggle-action="${a.id}" ${checked ? 'checked' : ''} style="width:18px;height:18px;accent-color:var(--md-sys-color-primary)">
                <div class="m3-list-body">
                  <div class="m3-title-sm">${esc(a.label)}</div>
                  <div class="m3-body-muted">${esc(a.description)}</div>
                </div>
              </label>`;
            }).join('')}
          </div>
        </div>`
      : `<div class="m3-card">
          <div class="m3-eyebrow">Root-session actions · returned</div>
          <p class="m3-body-muted">Read-only diagnostics executed inside the verified child during this run.</p>
          <div class="m3-pane-col" style="gap:8px">
            ${OPTIONAL_ACTIONS.filter(a => state.selectedActions.has(a.id)).map(a => `
              <div class="m3-kv-cell">
                <div class="m3-title-sm">${esc(a.label)}</div>
                <div class="m3-kv-sub">${esc(a.description)}</div>
                <div class="m3-raw-inline">${esc(a.output)}</div>
              </div>
            `).join('')}
          </div>
        </div>`;

    const howToReadHtml = state.sessionVerified
      ? `<div class="m3-card">
          <div class="m3-eyebrow">How to read this run</div>
          <div class="m3-list">
            <div class="m3-list-item"><span class="m3-list-lead done">✓</span><div class="m3-list-body"><div class="m3-title-sm">Direct proof, not a heuristic</div><div class="m3-body-muted">uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0.</div></div></div>
            <div class="m3-list-item"><span class="m3-list-lead">i</span><div class="m3-list-body"><div class="m3-title-sm">Some steps are ours</div><div class="m3-body-muted">Stage 1 permissive SELinux is RootMyPoco's own temporary path inside this run—not persistent tampering.</div></div></div>
            <div class="m3-list-item"><span class="m3-list-lead">i</span><div class="m3-list-body"><div class="m3-title-sm">Scope: this boot, this run</div><div class="m3-body-muted">No su is installed and no partition is written. Reboot clears temporary root and restores stock.</div></div></div>
          </div>
        </div>`
      : '';

    return `<div class="m3-pane-grid">
      <div class="m3-pane-col">
        <section class="m3-card m3-card-hero ${heroClass}" id="session-hero">
          <div class="m3-pill-row" style="justify-content:space-between">
            <span class="m3-pill m3-pill-on-tone">${state.sessionVerified ? 'VERIFIED THIS RUN' : 'BRIDGE READY'}</span>
            <span style="font-size:12px;opacity:.82">v0.4.0-alpha.4 · 2a934e5</span>
          </div>
          <h2 class="m3-headline">${state.sessionVerified ? 'Temporary root active' : 'Ready for a clean run'}</h2>
          <p class="m3-body-muted">${state.sessionVerified
            ? "Verified inside this boot's native child. Reboot clears root and restores stock state."
            : 'Exact POCO F4 munch profile matched. Use the Run root button to start staged execution.'}</p>
          <div class="m3-segments" aria-label="6 phase progress">
            ${TIMELINE_STEPS.map(() => `<div class="m3-segment ${state.sessionVerified ? 'done' : ''}"></div>`).join('')}
          </div>
          ${state.sessionVerified ? `<div class="m3-pill-row">
            <span class="m3-pill m3-pill-on-tone">MEMORY ONLY</span>
            <span class="m3-pill m3-pill-on-tone">uid 0 · clean gid</span>
            <span class="m3-pill m3-pill-on-tone">full effective caps</span>
          </div>` : ''}
          <div class="m3-btn-row">
            <button class="m3-btn m3-btn-outlined" id="open-recovery-btn" type="button">Recovery report</button>
          </div>
        </section>

        <section class="m3-kv-grid" aria-label="Quick diagnostics overview">
          <button class="m3-kv-cell clickable" type="button" data-jump-diag="checks">
            <span class="m3-kv-label">Offline checks</span>
            <span class="m3-kv-value">${goodCount}/${OFFLINE_CHECKS.length} clear</span>
            <span class="m3-kv-sub">Shell-visible scan</span>
          </button>
          <button class="m3-kv-cell clickable" type="button" data-jump-diag="integrity">
            <span class="m3-kv-label">Hardware proof</span>
            <span class="m3-kv-value">Locked · TEE</span>
            <span class="m3-kv-sub">Boot · verity · TEE</span>
          </button>
          <button class="m3-kv-cell clickable" type="button" data-jump-dest="history">
            <span class="m3-kv-label">Run archive</span>
            <span class="m3-kv-value">${state.runs.length} saved</span>
            <span class="m3-kv-sub">Local history only</span>
          </button>
          <button class="m3-kv-cell clickable" type="button" data-jump-diag="integrity">
            <span class="m3-kv-label">Play Integrity</span>
            <span class="m3-kv-value">Not configured</span>
            <span class="m3-kv-sub">Server required</span>
          </button>
        </section>

        ${actionsHtml}
        ${howToReadHtml}
      </div>

      <div class="m3-pane-col">
        <section class="m3-card">
          <div class="m3-eyebrow">Phase timeline</div>
          <div class="m3-list">
            ${TIMELINE_STEPS.map((s, idx) => `
              <div class="m3-list-item">
                <span class="m3-list-lead ${state.sessionVerified ? 'done' : ''}">${state.sessionVerified ? '✓' : idx + 1}</span>
                <div class="m3-list-body">
                  <div class="m3-title-sm">${esc(s.title)}</div>
                  <div class="m3-body-muted">${esc(s.detail)}</div>
                </div>
                ${s.ownPath && state.sessionVerified ? '<span class="m3-pill m3-pill-info">OUR PATH</span>' : ''}
              </div>
            `).join('')}
          </div>
        </section>

        <section class="m3-terminal">
          <div class="m3-terminal-head">
            <span>FIELD NOTES · LIVE TRACE</span>
            <span class="m3-terminal-status">${state.sessionVerified ? 'AUTO_RC=0' : 'IDLE'}</span>
            <button class="m3-btn m3-btn-text" style="min-height:28px;color:var(--md-ext-success)" data-copy-text="${esc(latestRun ? latestRun.log : '')}" type="button">Copy</button>
          </div>
          <pre>${esc(state.sessionVerified && latestRun ? latestRun.log : 'No native output yet. Start a run with the Run root button.')}</pre>
        </section>
      </div>
    </div>`;
  }

  function renderDiagnostics() {
    const good = OFFLINE_CHECKS.filter(c => c.tone === 'good').length;
    const warn = OFFLINE_CHECKS.filter(c => c.tone === 'warn').length;
    const info = OFFLINE_CHECKS.length - good - warn;

    const checksPane = `<div class="m3-pane-col" id="pane-checks">
      <section class="m3-card m3-card-success">
        <div class="m3-pill-row" style="gap:16px">
          <div style="background:rgba(0,0,0,0.14);border-radius:16px;padding:12px 16px;text-align:center">
            <div style="font-size:24px;font-weight:700;line-height:28px">${good}/${OFFLINE_CHECKS.length}</div>
            <div style="font-size:11px;font-weight:600">CLEAR</div>
          </div>
          <div style="flex:1;min-width:0">
            <h2 class="m3-title-lg">Offline checks clear</h2>
            <p class="m3-body-muted">${good} clear · ${warn} flagged · ${info} informational</p>
          </div>
        </div>
        <div><span class="m3-pill m3-pill-on-tone">TEMPORARY SESSION ≠ PERSISTENT ROOT</span></div>
      </section>

      ${OFFLINE_CHECKS.map(c => {
        const expanded = state.expandedChecks.has(c.id);
        const pillCls = c.tone === 'good' ? 'm3-pill-good' : c.tone === 'warn' ? 'm3-pill-warn' : 'm3-pill-info';
        const pillTxt = c.tone === 'good' ? 'CLEAR' : c.tone === 'warn' ? 'FLAGGED' : 'INFO';
        return `<article class="m3-card">
          <button type="button" data-toggle-check="${c.id}" style="display:flex;align-items:flex-start;gap:10px;text-align:left;width:100%">
            <div style="flex:1;min-width:0">
              <div class="m3-title-sm">${esc(c.title)}</div>
              <div class="m3-body-muted">${esc(c.detail)}</div>
            </div>
            <span class="m3-pill ${pillCls}">${pillTxt}</span>
            <span aria-hidden="true">${expanded ? '▴' : '▾'}</span>
          </button>
          ${expanded ? `<div class="m3-accordion-body">
            <div><div class="m3-eyebrow" style="font-size:10px">Observed</div><div class="m3-body">${esc(c.observed)}</div></div>
            <div><div class="m3-eyebrow" style="font-size:10px">How</div><div class="m3-body">${esc(c.how)}</div></div>
            <div><div class="m3-eyebrow" style="font-size:10px">Scope &amp; limit</div><div class="m3-body">${esc(c.scope)}</div></div>
            <div class="m3-raw-inline">${esc(c.raw)}</div>
            <div class="m3-pill-row">${c.tags.map(t => `<span class="m3-pill">${esc(t)}</span>`).join('')}</div>
          </div>` : ''}
        </article>`;
      }).join('')}

      <p class="m3-body-muted">A clean disk does not cancel a temporary memory root. RootMyPoco installs no su and writes no partition. These are shell-visible checks, not hardware attestation or Play Integrity; this app requests no network permission.</p>
    </div>`;

    const integrityPane = `<div class="m3-pane-col" id="pane-integrity">
      <section class="m3-card">
        <div class="m3-pill-row" style="justify-content:space-between">
          <div>
            <h2 class="m3-title-lg">Hardware attestation verified</h2>
            <p class="m3-body-muted">Live AndroidKeyStore probe + shell-reported boot properties · offline, no quota.</p>
          </div>
          <span class="m3-pill m3-pill-good">TEE VERIFIED</span>
        </div>
        <div class="m3-kv-grid">
          <div class="m3-kv-cell"><span class="m3-kv-label">Bootloader</span><span class="m3-kv-value">LOCKED</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">Verified boot</span><span class="m3-kv-value">GREEN</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">dm-verity</span><span class="m3-kv-value">ENFORCING</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">TEE backend</span><span class="m3-kv-value">TEE</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">StrongBox</span><span class="m3-kv-value">not reported</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">Checked</span><span class="m3-kv-value">offline · now</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">Key attestation</span><span class="m3-kv-value">TEE · VERIFIED · LOCKED=TRUE</span></div>
          <div class="m3-kv-cell"><span class="m3-kv-label">Attestation chain</span><span class="m3-kv-value">SIGNATURES OK · 4 CERTS</span></div>
        </div>

        <div class="m3-accordion-body">
          <button type="button" id="toggle-raw-att" style="display:flex;align-items:center;justify-content:space-between;width:100%">
            <span class="m3-eyebrow" style="margin:0">&lt;/&gt; Raw attestation record</span>
            <span aria-hidden="true">${state.rawAttestationOpen ? '▴' : '▾'}</span>
          </button>
          ${state.rawAttestationOpen ? `
            <div class="m3-kv-sub">DERIVED LOCALLY · NOT A PLAY RESPONSE</div>
            <div class="m3-terminal" style="padding:12px"><pre>${esc(RAW_ATTESTATION)}</pre></div>
          ` : ''}
        </div>
      </section>

      <section class="m3-card">
        <div class="m3-pill-row" style="justify-content:space-between">
          <div>
            <h2 class="m3-title-lg">Play Integrity · Not configured</h2>
            <p class="m3-body-muted">No trusted verification backend is configured in this build. No Play Integrity verdict is requested or displayed.</p>
          </div>
          <span class="m3-pill m3-pill-warn">SERVER REQUIRED</span>
        </div>
        <div class="m3-list">
          ${[
            ['Device integrity', 'MEETS_DEVICE_INTEGRITY'],
            ['Basic integrity', 'MEETS_BASIC_INTEGRITY'],
            ['Strong integrity', 'MEETS_STRONG_INTEGRITY'],
            ['App & account', 'appRecognitionVerdict · appLicensingVerdict'],
          ].map(([t, s]) => `<div class="m3-list-item">
            <span class="m3-list-lead">○</span>
            <div class="m3-list-body"><div class="m3-title-sm">${t}</div><div class="m3-body-muted" style="font-family:ui-monospace,monospace;font-size:11px">${s}</div></div>
            <span class="m3-pill">NOT CHECKED</span>
          </div>`).join('')}
        </div>
        <div class="m3-accordion-body">
          <div><div class="m3-eyebrow" style="font-size:10px">Device Integrity</div><div class="m3-raw-inline">○ ○ ○  NOT_CONFIGURED (server required)</div></div>
          <div><div class="m3-eyebrow" style="font-size:10px">App Integrity</div><div class="m3-raw-inline">UNEVALUATED · offline build</div></div>
          <div><div class="m3-eyebrow" style="font-size:10px">Account Details</div><div class="m3-raw-inline">UNEVALUATED · offline build</div></div>
          <div><div class="m3-eyebrow" style="font-size:10px">Request Details</div><div class="m3-raw-inline">com.rootmypoco.munch · no INTERNET permission</div></div>
        </div>
        <div class="m3-accordion-body">
          <div class="m3-eyebrow" style="font-size:10px">Prerequisites for optional backend</div>
          <p class="m3-body-muted">Google Cloud project with Play Integrity API enabled · Play Console linkage for package and signing certificate · trusted verification server · service-account credentials only on backend.</p>
        </div>
        <button class="m3-btn m3-btn-tonal" id="config-server-btn" type="button">Add verification server</button>
      </section>
      <p class="m3-body-muted">PASS is never shown without a real server response. Hardware signals are shell-visible properties paired with an offline AndroidKeyStore certificate chain check.</p>
    </div>`;

    const isExpandedViewport = window.innerWidth >= 840;
    return `
      <div class="m3-tabs m3-diagnostics-tabs" role="tablist" aria-label="Diagnostics sections">
        <button class="m3-tab" role="tab" type="button" data-diag-tab="checks" aria-selected="${state.diagnosticsTab === 'checks'}">Offline checks</button>
        <button class="m3-tab" role="tab" type="button" data-diag-tab="integrity" aria-selected="${state.diagnosticsTab === 'integrity'}">Hardware &amp; Play</button>
      </div>
      <div class="m3-pane-grid m3-diagnostics-grid">
        ${isExpandedViewport || state.diagnosticsTab === 'checks' ? checksPane : ''}
        ${isExpandedViewport || state.diagnosticsTab === 'integrity' ? integrityPane : ''}
      </div>
    `;
  }

  function renderHistory() {
    if (!state.runs.length) {
      return `<section class="m3-card">
        <h2 class="m3-title-lg">No runs recorded yet</h2>
        <p class="m3-body-muted">After a native attempt, its verdict, explanation, and durable trace appear here. Only the latest eight records stay on this device.</p>
        <div><button class="m3-btn m3-btn-tonal" type="button" data-jump-dest="session">Go to Session</button></div>
      </section>`;
    }
    const verifiedCount = state.runs.filter(r => r.verified).length;
    const pct = Math.round((verifiedCount / state.runs.length) * 100);
    const selected = state.runs.find(r => r.id === state.selectedRunId) || state.runs[0];
    const selectedIdx = state.runs.findIndex(r => r.id === selected.id);

    return `<div class="m3-pane-grid m3-history-grid">
      <div class="m3-pane-col">
        <section class="m3-card">
          <div class="m3-eyebrow">Observed reliability · this device only</div>
          <div class="m3-kv-grid" style="grid-template-columns:repeat(auto-fit,minmax(88px,1fr))">
            <div class="m3-kv-cell"><span class="m3-kv-label">Recorded</span><span class="m3-kv-value">${state.runs.length}</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Verified</span><span class="m3-kv-value" style="color:var(--md-ext-success)">${pct}%</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Interrupted*</span><span class="m3-kv-value" style="color:var(--md-ext-warning)">0</span></div>
          </div>
          <p class="m3-body-muted">Descriptive local history only. Small samples are not a stable reliability rate.</p>
        </section>

        <section class="m3-card">
          <div class="m3-pill-row" style="justify-content:space-between">
            <span class="m3-eyebrow">Saved runs (${state.runs.length})</span>
            <button class="m3-btn m3-btn-text" id="clear-history-btn" type="button">Clear</button>
          </div>
          <div class="m3-pane-col" style="gap:8px">
            ${state.runs.map((r, i) => `
              <button type="button" data-select-run="${r.id}" class="m3-kv-cell clickable" style="${r.id === selected.id ? 'background:var(--md-sys-color-secondary-container);color:var(--md-sys-color-on-secondary-container)' : ''}">
                <div style="display:flex;align-items:center;justify-content:space-between;gap:8px">
                  <span class="m3-title-sm">${r.verified ? '✓ Root verified' : '! ' + esc(r.title)}</span>
                  <span class="m3-kv-label">#${i + 1}</span>
                </div>
                <span class="m3-kv-sub" style="color:inherit;opacity:.8">${esc(r.timestamp)} · ${esc(r.duration)}</span>
              </button>
            `).join('')}
          </div>
        </section>
      </div>

      <div class="m3-pane-col">
        <section class="m3-card ${selected.verified ? 'm3-card-success' : 'm3-card-hero is-error'}">
          <div class="m3-pill-row" style="justify-content:space-between">
            <span class="m3-pill m3-pill-on-tone">RUN 0${selectedIdx + 1} · ${esc(selected.timestamp.toUpperCase())}</span>
            <span class="m3-pill m3-pill-on-tone">${selected.verified ? 'COMPLETE' : 'REVIEW'}</span>
          </div>
          <h2 class="m3-title-lg">${selected.verified ? 'Root verified' : esc(selected.title)}</h2>
          <p class="m3-body">${esc(selected.explanation)}</p>
          ${selected.verified ? `<div class="m3-pill-row">
            ${['uid 0', 'clean gid', 'full caps', 'ROOT_APP_OK', 'AUTO_RC=0', 'NATIVE_RC=0'].map(c => `<span class="m3-pill m3-pill-on-tone">✓ ${c}</span>`).join('')}
          </div>
          <div class="m3-accordion-body" style="background:rgba(0,0,0,0.12);color:inherit">
            <div class="m3-title-sm">Ours — this run only.</div>
            <div class="m3-body" style="opacity:.9">Verified root belongs to RootMyPoco's temporary native child. It is not persistent compromise; reboot clears it.</div>
          </div>` : ''}
        </section>

        <section class="m3-terminal">
          <div class="m3-terminal-head">
            <span>DURABLE TRACE · RUN 0${selectedIdx + 1}</span>
            <span class="m3-terminal-status">${selected.verified ? 'VERIFIED' : 'REVIEW'}</span>
            <button class="m3-btn m3-btn-text" style="min-height:28px;color:var(--md-ext-success)" data-copy-text="${esc(selected.log)}" type="button">Copy</button>
          </div>
          <pre>${esc(selected.log)}</pre>
        </section>
      </div>
    </div>`;
  }

  function renderSettings() {
    return `<div class="m3-pane-grid m3-settings-grid">
      <div class="m3-pane-col">
        <section class="m3-card">
          <div class="m3-eyebrow">Appearance</div>
          <div class="m3-segmented" role="group" aria-label="Theme mode">
            ${['system', 'light', 'dark'].map(m => `
              <button class="m3-seg-btn" type="button" data-theme-mode="${m}" aria-pressed="${state.themeMode === m}">${m[0].toUpperCase() + m.slice(1)}</button>
            `).join('')}
          </div>
          <div class="m3-list">
            <div class="m3-list-item">
              <div class="m3-list-body">
                <div class="m3-title-sm">Material You dynamic color</div>
                <div class="m3-body-muted">Match system wallpaper tones on Android 13+; off uses M3 Expressive Violet.</div>
              </div>
              <button class="m3-switch" type="button" role="switch" id="dynamic-switch" aria-checked="${state.dynamicColor}" aria-label="Material You dynamic color"><span class="m3-switch-thumb"></span></button>
            </div>
          </div>
        </section>

        <section class="m3-card">
          <div class="m3-eyebrow">Safeguards &amp; bridge</div>
          <div class="m3-list">
            <div class="m3-list-item"><div class="m3-list-body"><div class="m3-title-sm">Fresh Enforcing boot gate</div><div class="m3-body-muted">Exact kernel, shell uid 2000, Enforcing SELinux, and this-boot marker.</div></div><span class="m3-pill m3-pill-good">LOCKED ON</span></div>
            <div class="m3-list-item"><div class="m3-list-body"><div class="m3-title-sm">Dual payload SHA-256 verification</div><div class="m3-body-muted">Bundled asset and staged file must both match pinned digest.</div></div><span class="m3-pill m3-pill-good">LOCKED ON</span></div>
            <div class="m3-list-item"><div class="m3-list-body"><div class="m3-title-sm">Memory-only temporary root</div><div class="m3-body-muted">No partition written; reboot restores stock state.</div></div><span class="m3-pill m3-pill-good">ENFORCED</span></div>
            <div class="m3-list-item"><div class="m3-list-body"><div class="m3-title-sm">Privileged Shizuku bridge</div><div class="m3-body-muted">Running — permission granted</div></div><span class="m3-pill m3-pill-good">GRANTED</span></div>
            <div class="m3-list-item">
              <div class="m3-list-body">
                <div class="m3-title-sm">Live log polling · 1200 ms</div>
                <div class="m3-body-muted">${state.pollingEnabled ? 'Streams durable trace while active (safety watchdog always active).' : 'Final trace only (safety watchdog stays active at 2500 ms).'}</div>
              </div>
              <button class="m3-switch" type="button" role="switch" id="polling-switch" aria-checked="${state.pollingEnabled}" aria-label="Live log polling"><span class="m3-switch-thumb"></span></button>
            </div>
          </div>
        </section>
      </div>

      <div class="m3-pane-col">
        <section class="m3-card">
          <div class="m3-eyebrow">Payload &amp; build identity</div>
          <div class="m3-kv-grid">
            <div class="m3-kv-cell"><span class="m3-kv-label">App version</span><span class="m3-kv-value">v0.4.0-alpha.4</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Payload build</span><span class="m3-kv-value">2a934e5 · 63.4 KB</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Payload SHA-256</span><span class="m3-kv-value">6337bc73…b37377</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Signer</span><span class="m3-kv-value">6a4a3181…fa0d</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Updates</span><span class="m3-kv-value">Manual · offline</span></div>
            <div class="m3-kv-cell"><span class="m3-kv-label">Min Android</span><span class="m3-kv-value">13 · API 33</span></div>
          </div>
          <p class="m3-body-muted">Local run archive · ${state.runs.length} saved on this device</p>
          <button class="m3-btn m3-btn-outlined" id="check-updates-btn" type="button">Check releases on GitHub ↗</button>
        </section>
        <p class="m3-body-muted">Experimental temporary in-memory kernel research tool for POCO F4 (munch) only. Root is lost on reboot, no partition is modified, and GPL-2.0-only upstream attributions are in NOTICE. This build requests zero network permissions.</p>
      </div>
    </div>`;
  }

  function renderModal() {
    const backdrop = document.getElementById('modal-backdrop');
    const dialog = document.getElementById('modal-dialog');
    if (!state.modal) {
      backdrop.hidden = true;
      dialog.innerHTML = '';
      return;
    }
    backdrop.hidden = false;
    if (state.modal === 'run') {
      dialog.innerHTML = `
        <h2 class="m3-title-lg">Run temporary root?</h2>
        <p class="m3-body-muted">Experimental kernel research tool for your own POCO F4 only. Root is temporary and memory-only; reboot restores stock. Never blind-retry after a panic.</p>
        <div class="m3-btn-row" style="justify-content:flex-end">
          <button class="m3-btn m3-btn-text" data-close-modal type="button">Cancel</button>
          <button class="m3-btn m3-btn-filled" id="confirm-run-btn" type="button">Run temporary root</button>
        </div>`;
    } else if (state.modal === 'reboot') {
      dialog.innerHTML = `
        <h2 class="m3-title-lg">Reboot the phone?</h2>
        <p class="m3-body-muted">A reboot clears temporary root and restores stock state. Save anything important first. RootMyPoco will request the reboot through Shizuku.</p>
        <div class="m3-btn-row" style="justify-content:flex-end">
          <button class="m3-btn m3-btn-text" data-close-modal type="button">Cancel</button>
          <button class="m3-btn m3-btn-filled" id="confirm-reboot-btn" type="button">Reboot now</button>
        </div>`;
    } else if (state.modal === 'recovery') {
      dialog.innerHTML = `
        <h2 class="m3-title-lg">Verified, safely.</h2>
        <div class="m3-card m3-card-success" style="padding:16px">
          <div class="m3-title-sm">Root was verified.</div>
          <p class="m3-body">uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0</p>
        </div>
        <div class="m3-card" style="padding:14px">
          <div class="m3-title-sm">The phone is safe.</div>
          <p class="m3-body-muted">RootMyPoco changes kernel memory only. A reboot clears temporary root, Permissive SELinux and credential changes. No partition is modified.</p>
        </div>
        <div class="m3-btn-row" style="justify-content:flex-end">
          <button class="m3-btn m3-btn-outlined" id="recovery-trace-btn" type="button">Inspect trace</button>
          <button class="m3-btn m3-btn-filled" data-close-modal type="button">Close</button>
        </div>`;
    } else if (state.modal === 'clear-history') {
      dialog.innerHTML = `
        <h2 class="m3-title-lg">Clear local run history?</h2>
        <p class="m3-body-muted">Removes ${state.runs.length} saved local run records. Does not touch /data/local/tmp.</p>
        <div class="m3-btn-row" style="justify-content:flex-end">
          <button class="m3-btn m3-btn-text" data-close-modal type="button">Keep</button>
          <button class="m3-btn m3-btn-filled" id="confirm-clear-btn" type="button">Clear</button>
        </div>`;
    }

    dialog.querySelectorAll('[data-close-modal]').forEach(b => b.addEventListener('click', () => { state.modal = null; renderModal(); }));
    const runBtn = document.getElementById('confirm-run-btn');
    if (runBtn) runBtn.addEventListener('click', () => { state.sessionVerified = true; state.modal = null; renderAll(); showSnackbar('Temporary root verified for this session'); });
    const rebootBtn = document.getElementById('confirm-reboot-btn');
    if (rebootBtn) rebootBtn.addEventListener('click', () => { state.sessionVerified = false; state.modal = null; renderAll(); showSnackbar('Reboot requested through Shizuku (stock restored)'); });
    const recTrace = document.getElementById('recovery-trace-btn');
    if (recTrace) recTrace.addEventListener('click', () => { state.modal = null; state.destination = 'history'; renderAll(); });
    const clearBtn = document.getElementById('confirm-clear-btn');
    if (clearBtn) clearBtn.addEventListener('click', () => { state.runs = []; state.modal = null; renderAll(); showSnackbar('Local run history cleared'); });
  }

  function bindMainEvents() {
    document.querySelectorAll('[data-jump-diag]').forEach(el => {
      el.addEventListener('click', () => {
        state.destination = 'diagnostics';
        state.diagnosticsTab = el.getAttribute('data-jump-diag');
        renderAll();
      });
    });
    document.querySelectorAll('[data-jump-dest]').forEach(el => {
      el.addEventListener('click', () => {
        state.destination = el.getAttribute('data-jump-dest');
        renderAll();
      });
    });
    document.querySelectorAll('[data-toggle-action]').forEach(el => {
      el.addEventListener('change', () => {
        const id = el.getAttribute('data-toggle-action');
        if (el.checked) state.selectedActions.add(id); else state.selectedActions.delete(id);
      });
    });
    document.querySelectorAll('[data-toggle-check]').forEach(el => {
      el.addEventListener('click', () => {
        const id = el.getAttribute('data-toggle-check');
        if (state.expandedChecks.has(id)) state.expandedChecks.delete(id); else state.expandedChecks.add(id);
        renderMain();
      });
    });
    document.querySelectorAll('[data-diag-tab]').forEach(el => {
      el.addEventListener('click', () => {
        state.diagnosticsTab = el.getAttribute('data-diag-tab');
        renderMain();
      });
    });
    const rawBtn = document.getElementById('toggle-raw-att');
    if (rawBtn) rawBtn.addEventListener('click', () => { state.rawAttestationOpen = !state.rawAttestationOpen; renderMain(); });

    const recBtn = document.getElementById('open-recovery-btn');
    if (recBtn) recBtn.addEventListener('click', () => { state.modal = 'recovery'; renderModal(); });

    document.querySelectorAll('[data-select-run]').forEach(el => {
      el.addEventListener('click', () => {
        state.selectedRunId = Number(el.getAttribute('data-select-run'));
        renderMain();
      });
    });
    const clearHistBtn = document.getElementById('clear-history-btn');
    if (clearHistBtn) clearHistBtn.addEventListener('click', () => { state.modal = 'clear-history'; renderModal(); });

    document.querySelectorAll('[data-copy-text]').forEach(el => {
      el.addEventListener('click', () => {
        const text = el.getAttribute('data-copy-text') || '';
        if (navigator.clipboard) navigator.clipboard.writeText(text).catch(() => {});
        showSnackbar('Trace copied to clipboard');
      });
    });

    document.querySelectorAll('[data-theme-mode]').forEach(el => {
      el.addEventListener('click', () => {
        state.themeMode = el.getAttribute('data-theme-mode');
        applyTheme();
        renderMain();
        showSnackbar(`Theme set to ${state.themeMode}`);
      });
    });
    const dynSw = document.getElementById('dynamic-switch');
    if (dynSw) dynSw.addEventListener('click', () => { state.dynamicColor = !state.dynamicColor; renderMain(); showSnackbar(`Dynamic color ${state.dynamicColor ? 'enabled' : 'disabled'}`); });
    const pollSw = document.getElementById('polling-switch');
    if (pollSw) pollSw.addEventListener('click', () => { state.pollingEnabled = !state.pollingEnabled; renderMain(); showSnackbar(`Live polling ${state.pollingEnabled ? 'ON' : 'OFF'}`); });
    const updBtn = document.getElementById('check-updates-btn');
    if (updBtn) updBtn.addEventListener('click', () => showSnackbar('Opens GitHub releases in browser (no INTERNET permission in APK)'));
  }

  function renderMain() {
    const main = document.getElementById('main-content');
    if (state.destination === 'session') main.innerHTML = renderSession();
    else if (state.destination === 'diagnostics') main.innerHTML = renderDiagnostics();
    else if (state.destination === 'history') main.innerHTML = renderHistory();
    else main.innerHTML = renderSettings();
    bindMainEvents();
  }

  function renderAll() {
    applyTheme();
    renderNav();
    renderTopBar();
    renderMain();
    renderModal();
  }

  // Static shell listeners
  document.getElementById('rail-toggle').addEventListener('click', () => {
    state.railCollapsed = !state.railCollapsed;
    renderNav();
  });
  document.getElementById('search-open-btn').addEventListener('click', () => {
    state.searchOpen = true;
    renderTopBar();
    document.getElementById('global-search-input').focus();
  });
  document.getElementById('search-close-btn').addEventListener('click', () => {
    state.searchOpen = false;
    state.searchQuery = '';
    renderTopBar();
  });
  document.getElementById('search-clear-btn').addEventListener('click', () => {
    state.searchQuery = '';
    renderTopBar();
    document.getElementById('global-search-input').focus();
  });
  document.getElementById('global-search-input').addEventListener('input', e => {
    state.searchQuery = e.target.value;
    renderTopBar();
  });
  document.getElementById('refresh-diag-btn').addEventListener('click', () => {
    showSnackbar('Offline diagnostics refreshed');
  });
  document.querySelectorAll('[data-canonical-fab]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.modal = state.sessionVerified ? 'reboot' : 'run';
      renderModal();
    });
  });
  document.getElementById('modal-backdrop').addEventListener('click', e => {
    if (e.target.id === 'modal-backdrop') { state.modal = null; renderModal(); }
  });
  window.addEventListener('resize', () => {
    if (state.destination === 'diagnostics') renderMain();
  });

  renderAll();
})();
