/* RootMyPoco · interactive nine-direction review with custom comparison selection */
(() => {
  "use strict";
  const DESIGNS = ["a", "b", "c", "d", "e", "f", "g", "h", "i"];
  const SCREENS = ["home", "live", "checks", "integrity", "history", "settings", "recovery"];
  const ACCENTS = { a: "#62e6b5", b: "#39edff", c: "#e6b878", d: "#cba8ff", e: "#8cecff", f: "#62d4ff", g: "#ff6259", h: "#ffd447", i: "#ffb9a5" };
  const NAV_ALIASES = {
    d: { integrity: "checks", recovery: "history" }, e: { integrity: "checks", recovery: "history" },
    f: { integrity: "checks", recovery: "history" }, g: {},
    h: { integrity: "checks", recovery: "history" }, i: { integrity: "checks", recovery: "history" },
  };
  const SCREEN_META = { home: ["Home", "01"], live: ["Live Root", "02"], checks: ["Checks", "03"], integrity: ["Integrity", "04"], history: ["History", "05"], settings: ["Settings", "06"], recovery: ["Recovery", "07"] };
  const SHORT_NAMES = { a: "Aurora", b: "Neon", c: "Calm", d: "Bloom", e: "Glass", f: "Fluent", g: "Glyph", h: "Brick", i: "Clay" };
  const DEFAULT_MIX = { home: "d", live: "e", checks: "f", integrity: "g", history: "h", settings: "i", recovery: "c" };
  const FINAL_MIX = { home: "i", live: "e", checks: "d", integrity: "d", history: "i", settings: "d", recovery: "e" };
  const root = document.documentElement;
  const stageEl = document.querySelector(".review-stage");
  const tabs = Array.from(document.querySelectorAll(".review-tab"));
  const panes = Array.from(document.querySelectorAll(".concept-pane"));
  const screenButtons = Array.from(document.querySelectorAll(".screen-button"));
  const positionEl = document.querySelector(".screen-position");
  const compareToggle = document.getElementById("compare-toggle");
  const compareMenu = document.getElementById("compare-menu");
  const compareOptions = document.getElementById("compare-options");
  const compareApply = document.getElementById("compare-apply");
  const compareExit = document.getElementById("compare-exit");
  const compareClose = document.getElementById("compare-close");
  const mixToggle = document.getElementById("mix-toggle");
  const mixDialog = document.getElementById("mix-dialog");
  const mixRows = document.getElementById("mix-rows");
  const mixApply = document.getElementById("mix-apply");
  const mixExit = document.getElementById("mix-exit");
  const mixClose = document.getElementById("mix-close");
  const mixStatus = document.getElementById("mix-status");
  const mixBanner = document.getElementById("mix-banner");
  const mixBannerTitle = document.getElementById("mix-banner-title");
  const mixBannerSub = document.getElementById("mix-banner-sub");
  const themeToolbar = document.getElementById("theme-toolbar");
  const themeDesignButtons = Array.from(document.querySelectorAll("[data-theme-design]"));
  const themeAppearanceButtons = Array.from(document.querySelectorAll("[data-theme-appearance]"));
  const mixEdit = document.getElementById("mix-edit");
  const mixStepper = document.getElementById("mix-stepper");
  const mixKicker = document.getElementById("mix-kicker");
  const mixTitle = document.getElementById("mix-dialog-title");
  const mixIntro = document.getElementById("mix-intro");
  const mixPrev = document.getElementById("mix-prev");
  const MIX_STORE = "rootmypoco.mix.v1";
  let savedMix = null;
  try { savedMix = JSON.parse(localStorage.getItem(MIX_STORE) || "null"); } catch { savedMix = null; }
  const state = { design: "a", screen: "home", compare: false, compareKeys: [], mixMode: false, mixStep: 0, themeMode: false, themeDesign: "e", themeAppearance: "dark", mix: { ...DEFAULT_MIX, ...(savedMix && typeof savedMix === "object" ? savedMix : {}) } };

  /* Build the chooser from the A–I tabs so labels and colours stay in sync. */
  tabs.forEach((tab) => {
    const key = tab.dataset.design;
    const name = tab.querySelector("strong").textContent;
    const label = document.createElement("label");
    label.className = "compare-option";
    label.style.setProperty("--opt-accent", ACCENTS[key]);
    const input = document.createElement("input");
    input.type = "checkbox";
    input.value = key;
    input.setAttribute("data-compare-key", "");
    const ui = document.createElement("span");
    ui.className = "compare-option-ui";
    ui.innerHTML = `<span class="compare-letter">${key.toUpperCase()}</span><span class="compare-name">${name}</span><span class="compare-check" aria-hidden="true"></span>`;
    label.append(input, ui);
    compareOptions.append(label);
  });
  const compareInputs = Array.from(compareOptions.querySelectorAll("input[data-compare-key]"));

  /* Build the My Mix matrix: one row per screen, one checkbox per design. */
  SCREENS.forEach((screen) => {
    const row = document.createElement("div");
    row.className = "mix-row";
    row.dataset.mixRow = screen;
    const label = document.createElement("div");
    label.className = "mix-row-label";
    label.innerHTML = `<span class="mix-step">${SCREEN_META[screen][1]}</span><span><strong>${SCREEN_META[screen][0]}</strong><small data-mix-picked>Choose a direction</small></span>`;
    const choices = document.createElement("div");
    choices.className = "mix-choices";
    DESIGNS.forEach((key) => {
      const choice = document.createElement("label");
      choice.className = "mix-choice";
      choice.style.setProperty("--opt-accent", ACCENTS[key]);
      const input = document.createElement("input");
      input.type = "checkbox";
      input.dataset.mixScreen = screen;
      input.value = key;
      input.setAttribute("aria-label", `${SCREEN_META[screen][0]} from ${tabs.find((t) => t.dataset.design === key).querySelector("strong").textContent}`);
      const ui = document.createElement("span");
      ui.className = "mix-choice-ui";
      ui.innerHTML = `<span class="mix-choice-letter">${key.toUpperCase()}</span><span class="mix-choice-name">${SHORT_NAMES[key]}</span><span class="mix-choice-check" aria-hidden="true"></span>`;
      choice.append(input, ui);
      choices.append(choice);
    });
    row.append(label, choices);
    mixRows.append(row);
  });
  const mixInputs = Array.from(mixRows.querySelectorAll("input[data-mix-screen]"));
  SCREENS.forEach((screen, index) => {
    const btn = document.createElement("button");
    btn.type = "button"; btn.className = "mix-step-btn"; btn.dataset.mixStep = screen;
    btn.setAttribute("aria-label", `Mix ${index + 1} of 7: ${SCREEN_META[screen][0]}`);
    btn.innerHTML = `<span class="step-no">${String(index + 1).padStart(2, "0")}</span><span class="step-name">${SCREEN_META[screen][0]}</span><span class="step-choice" data-step-choice>·</span>`;
    btn.addEventListener("click", () => goMixStep(index));
    mixStepper.append(btn);
  });

  function mixChecked() {
    const picked = {};
    SCREENS.forEach((screen) => {
      const input = mixInputs.find((candidate) => candidate.dataset.mixScreen === screen && candidate.checked);
      if (input) picked[screen] = input.value;
    });
    return picked;
  }

  function designName(key) { return tabs.find((tab) => tab.dataset.design === key)?.querySelector("strong").textContent || "Not chosen"; }
  function saveMix() { try { localStorage.setItem(MIX_STORE, JSON.stringify(state.mix)); } catch { /* private mode: in-memory + URL still work */ } }
  function updateMixControls() {
    const picked = state.mix;
    const current = SCREENS[state.mixStep];
    const key = picked[current];
    const count = SCREENS.filter((screen) => Boolean(picked[screen])).length;
    mixRows.querySelectorAll(".mix-row").forEach((row) => row.classList.toggle("is-current", row.dataset.mixRow === current));
    SCREENS.forEach((screen) => {
      const small = mixRows.querySelector(`[data-mix-row="${screen}"] [data-mix-picked]`);
      if (small) small.textContent = picked[screen] ? `Saved: ${designName(picked[screen])}` : "Pick one design";
    });
    mixStepper.querySelectorAll(".mix-step-btn").forEach((btn, index) => {
      const screen = SCREENS[index];
      const chosen = picked[screen];
      btn.classList.toggle("is-active", index === state.mixStep);
      btn.classList.toggle("is-saved", Boolean(chosen));
      btn.style.setProperty?.("--step-accent", chosen ? ACCENTS[chosen] : "#ffd447");
      btn.style.setProperty("--step-accent", chosen ? ACCENTS[chosen] : "#ffd447");
      const slot = btn.querySelector("[data-step-choice]");
      if (slot) slot.textContent = chosen ? chosen.toUpperCase() : "·";
    });
    const n = state.mixStep + 1;
    const next = SCREENS[state.mixStep + 1];
    mixKicker.textContent = `My Mix · Step ${n} of 7 · ${SCREEN_META[current][0]}`;
    mixTitle.textContent = `Pick ${SCREEN_META[current][0]}’s design.`;
    mixIntro.textContent = key ? `Saved: ${SCREEN_META[current][0]} uses ${designName(key)}. Live preview updated.${next ? ` Continue to ${SCREEN_META[next][0]}.` : " Finish to view your complete mix."}` : `Choose one design for ${SCREEN_META[current][0]}. Your choice saves instantly and updates the live preview.`;
    mixApply.disabled = !key;
    mixApply.textContent = next ? `Save & next: ${SCREEN_META[next][0]} →` : "Finish & view mix ✓";
    mixPrev.disabled = state.mixStep === 0;
    mixExit.hidden = !state.mixMode;
    mixStatus.innerHTML = key ? `<b>✓ Saved</b> ${SCREEN_META[current][0]} → ${designName(key)} · ${count}/7 saved` : `<b>${count}/7</b> saved · choose one for ${SCREEN_META[current][0]}`;
  }

  function syncMixFromState() {
    mixInputs.forEach((input) => { input.checked = state.mix[input.dataset.mixScreen] === input.value; });
    updateMixControls();
  }

  function goMixStep(index) {
    state.mixStep = Math.max(0, Math.min(SCREENS.length - 1, index));
    state.screen = SCREENS[state.mixStep];
    state.mixMode = true;
    state.compare = false;
    saveMix();
    updateMixControls();
    apply();
  }

  function setMixDialog(open) {
    mixDialog.hidden = !open;
    mixToggle.setAttribute("aria-expanded", open ? "true" : "false");
    document.body?.classList.toggle("mix-studio-open", open);
    if (open) {
      state.mixMode = true;
      state.compare = false;
      state.themeMode = false;
      setCompareMenu(false);
      state.mixStep = Math.max(0, SCREENS.indexOf(state.screen));
      syncMixFromState();
      apply();
      const current = SCREENS[state.mixStep];
      const first = mixInputs.find((input) => input.dataset.mixScreen === current && input.checked) || mixInputs.find((input) => input.dataset.mixScreen === current);
      first?.focus({ preventScroll: true });
    }
  }

  function checkedKeys() {
    return DESIGNS.filter((key) => compareInputs.some((input) => input.value === key && input.checked));
  }

  function updateCompareControls() {
    const count = checkedKeys().length;
    compareApply.disabled = count < 2;
    compareApply.textContent = count < 2 ? "Pick at least 2" : `Compare ${count} selected`;
    compareExit.hidden = !state.compare;
  }

  function syncMenuFromState() {
    compareInputs.forEach((input) => { input.checked = state.compareKeys.includes(input.value); });
    updateCompareControls();
  }

  function setCompareMenu(open) {
    compareMenu.hidden = !open;
    compareToggle.setAttribute("aria-expanded", open ? "true" : "false");
    if (open) {
      syncMenuFromState();
      const first = compareInputs.find((input) => input.checked) || compareInputs[0];
      first?.focus({ preventScroll: true });
    }
  }

  function readHash() {
    const raw = decodeURIComponent((window.location.hash || "").replace(/^#/, "")).trim().toLowerCase();
    if (!raw) return;
    const parts = raw.split("/").filter(Boolean);
    if (parts[0] === "theme") {
      state.themeMode = true;
      state.compare = false;
      state.mixMode = false;
      if (["e", "d", "i"].includes(parts[1])) state.themeDesign = parts[1];
      if (["dark", "light"].includes(parts[2])) state.themeAppearance = parts[2];
      if (parts[3] && SCREENS.includes(parts[3])) state.screen = parts[3];
      return;
    }
    state.themeMode = false;
    if (parts[0] === "mix") {
      state.mixMode = true;
      state.compare = false;
      if (parts[1]) {
        const keys = parts[1].split(",");
        if (keys.length === SCREENS.length && keys.every((key) => DESIGNS.includes(key))) {
          SCREENS.forEach((screen, index) => { state.mix[screen] = keys[index]; });
        }
      }
      if (parts[2] && SCREENS.includes(parts[2])) state.screen = parts[2];
      state.mixStep = Math.max(0, SCREENS.indexOf(state.screen));
      return;
    }
    state.mixMode = false;
    if (parts[0] === "compare") {
      state.compare = true;
      let screenIndex = 1;
      if (parts[1] && parts[1].includes(",")) {
        const requested = parts[1].split(",").filter((key) => DESIGNS.includes(key));
        if (requested.length >= 2) state.compareKeys = DESIGNS.filter((key) => requested.includes(key));
        screenIndex = 2;
      }
      if (parts[screenIndex] && SCREENS.includes(parts[screenIndex])) state.screen = parts[screenIndex];
      if (state.compareKeys.length < 2) state.compareKeys = ["a", "b", "c"];
      return;
    }
    state.compare = false;
    if (DESIGNS.includes(parts[0])) state.design = parts[0];
    if (parts[1] && SCREENS.includes(parts[1])) state.screen = parts[1];
  }

  function hashForState() {
    if (state.themeMode) return `#theme/${state.themeDesign}/${state.themeAppearance}/${state.screen}`;
    if (state.mixMode) return `#mix/${SCREENS.map((screen) => state.mix[screen]).join(",")}/${state.screen}`;
    return state.compare ? `#compare/${state.compareKeys.join(",")}/${state.screen}` : `#${state.design}/${state.screen}`;
  }

  function syncHash() {
    const target = hashForState();
    if (window.location.hash !== target) history.replaceState(null, "", target);
  }

  function setMenu(app, open) {
    if (!app || app.dataset.app !== "c") return;
    app.classList.toggle("menu-open", open);
    const menu = app.querySelector(".c-menu");
    if (menu) menu.setAttribute("aria-hidden", open ? "false" : "true");
    app.querySelectorAll("[data-menu-toggle]").forEach((btn) => btn.setAttribute("aria-expanded", open ? "true" : "false"));
  }

  function apply() {
    const mixSource = state.mix[state.screen];
    const isTheme = state.themeMode;
    const themeSource = isTheme ? state.themeDesign : null;
    const themePaneSource = isTheme ? FINAL_MIX[state.screen] : null;
    const isFinal = state.mixMode && SCREENS.every((screen) => state.mix[screen] === FINAL_MIX[screen]);
    const isFinalLook = isFinal || isTheme;
    root.style.setProperty("--active-accent", state.compare ? "#ece5d5" : isTheme ? ACCENTS[themeSource] : state.mixMode ? (ACCENTS[mixSource] || "#ffd447") : ACCENTS[state.design]);
    document.body?.classList.toggle("is-comparing", state.compare);
    stageEl.classList.toggle("is-compare", state.compare);
    stageEl.classList.toggle("is-mix", state.mixMode);
    stageEl.classList.toggle("is-theme", isTheme);
    document.body?.classList.toggle("is-final", isFinalLook);
    for (const cls of ["theme-mode", "theme-d", "theme-e", "theme-i", "theme-dark", "theme-light"]) document.body?.classList.remove(cls);
    if (isTheme) for (const cls of ["theme-mode", `theme-${state.themeDesign}`, `theme-${state.themeAppearance}`]) document.body?.classList.add(cls);
    const themeNames = { e: "Liquid Glass", d: "M3 Bloom", i: "Soft Clay" };
    document.title = isTheme ? `${themeNames[state.themeDesign]} · ${state.themeAppearance === "dark" ? "Dark" : "Light"} — RootMyPoco Final Themes` : isFinal ? "RootMyPoco · Final Edition — Standardized Mix" : "RootMyPoco · Nine distinct app directions";
    themeToolbar.hidden = !isTheme;
    themeDesignButtons.forEach((btn) => btn.setAttribute("aria-pressed", btn.dataset.themeDesign === state.themeDesign ? "true" : "false"));
    themeAppearanceButtons.forEach((btn) => btn.setAttribute("aria-pressed", btn.dataset.themeAppearance === state.themeAppearance ? "true" : "false"));
    if (isTheme) {
      /* Settings always comes from the approved Final Edition (D · M3 Bloom) pane. */
      const app = document.querySelector('.app[data-app="d"]');
      app?.querySelectorAll('article[data-screen="settings"] .d-segment span').forEach((span) => {
        const label = span.textContent.trim();
        span.classList.toggle("on", (state.themeAppearance === "dark" && label === "DARK") || (state.themeAppearance === "light" && label === "LIGHT"));
      });
    }

    tabs.forEach((tab) => {
      const active = !state.compare && !state.mixMode && !state.themeMode && tab.dataset.design === state.design;
      const picked = state.compare && state.compareKeys.includes(tab.dataset.design);
      tab.classList.toggle("is-active", active);
      tab.classList.toggle("is-compare-picked", picked);
      tab.setAttribute("aria-selected", active ? "true" : "false");
      tab.tabIndex = tab.dataset.design === state.design ? 0 : -1;
    });

    panes.forEach((pane) => {
      const visible = state.compare ? state.compareKeys.includes(pane.dataset.concept) : state.themeMode ? pane.dataset.concept === themePaneSource : state.mixMode ? pane.dataset.concept === mixSource : pane.dataset.concept === state.design;
      pane.classList.toggle("is-active", state.themeMode ? pane.dataset.concept === themePaneSource : state.mixMode ? pane.dataset.concept === mixSource : !state.compare && pane.dataset.concept === state.design);
      pane.hidden = !visible;
    });

    compareToggle.setAttribute("aria-pressed", state.compare ? "true" : "false");
    compareToggle.querySelector("strong").textContent = state.compare ? `Comparing ${state.compareKeys.length}` : "Compare designs";
    compareToggle.querySelector("small").textContent = state.compare ? "Edit selection" : "Pick any designs";
    mixToggle.setAttribute("aria-pressed", state.mixMode ? "true" : "false");
    mixToggle.querySelector("strong").textContent = isFinal ? "Final Edition" : state.mixMode ? "My Mix active" : "My Mix";
    mixToggle.querySelector("small").textContent = isFinal ? "Standardized selected mix" : state.mixMode ? "Edit 7-screen mix" : "Customize every screen";
    mixBanner.hidden = !state.mixMode;
    if (state.mixMode) {
      const assigned = SCREENS.filter((screen) => Boolean(state.mix[screen])).length;
      mixBannerTitle.textContent = isFinal ? `Final Edition · ${SCREEN_META[state.screen][0]} from ${designName(mixSource)}` : mixSource ? `${SCREEN_META[state.screen][0]} from ${designName(mixSource)}` : `${SCREEN_META[state.screen][0]} still needs a design`;
      mixBannerSub.textContent = isFinal ? `Standardized mix · unified type, spacing & navigation · screen ${SCREEN_META[state.screen][1]} of 07` : `Your hybrid preview · screen ${SCREEN_META[state.screen][1]} of 07 · ${assigned}/7 screens saved`;
    }

    screenButtons.forEach((btn) => {
      const active = btn.dataset.screen === state.screen;
      btn.classList.toggle("is-active", active);
      btn.setAttribute("aria-pressed", active ? "true" : "false");
    });
    const index = SCREENS.indexOf(state.screen);
    if (positionEl) positionEl.textContent = `${String(index + 1).padStart(2, "0")} / ${String(SCREENS.length).padStart(2, "0")}`;

    document.querySelectorAll(".app[data-app]").forEach((app) => {
      app.dataset.activeScreen = state.screen;
      if (app.dataset.app === "a") {
        app.querySelectorAll(".a-rail-btn").forEach((btn) => {
          const active = btn.dataset.go === state.screen;
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-current", active ? "page" : "false");
        });
      }
      if (app.dataset.app === "b") {
        const dockMap = { home: "home", live: "live", checks: "checks", integrity: "checks", history: "history", recovery: "history", settings: "settings" };
        app.querySelectorAll(".b-dock button").forEach((btn) => {
          const active = btn.dataset.go === dockMap[state.screen];
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-current", active ? "page" : "false");
        });
      }
      if (app.dataset.app === "c") {
        const chapter = app.querySelector("[data-c-chapter]");
        if (chapter) chapter.textContent = `Ch. ${String(index + 1).padStart(2, "0")}`;
        app.querySelectorAll(".c-menu-item").forEach((btn) => {
          const active = btn.dataset.go === state.screen;
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-current", active ? "page" : "false");
        });
        app.querySelectorAll(".c-bottom-nav [data-nav]").forEach((btn) => {
          const active = btn.dataset.go === state.screen;
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-current", active ? "page" : "false");
        });
        if (app.classList.contains("menu-open")) setMenu(app, false);
      }
      if (Object.prototype.hasOwnProperty.call(NAV_ALIASES, app.dataset.app)) {
        const activeGo = NAV_ALIASES_SAFE(app.dataset.app)[state.screen] || state.screen;
        app.querySelectorAll("[data-nav]").forEach((btn) => {
          const active = btn.dataset.go === activeGo;
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-current", active ? "page" : "false");
        });
        const fTitle = app.querySelector("[data-f-title]");
        if (fTitle) fTitle.textContent = state.screen.charAt(0).toUpperCase() + state.screen.slice(1);
      }
    });
    updateCompareControls();
    syncHash();
  }

  function NAV_ALIASES_SAFE(key) { return NAV_ALIASES[key]; }

  function selectDesign(design) {
    if (!DESIGNS.includes(design)) return;
    state.design = design;
    state.compare = false;
    state.mixMode = false;
    state.themeMode = false;
    setCompareMenu(false);
    setMixDialog(false);
    apply();
  }

  function selectScreen(screen) {
    if (!SCREENS.includes(screen)) return;
    state.screen = screen;
    apply();
  }

  tabs.forEach((tab, i) => {
    tab.addEventListener("click", () => selectDesign(tab.dataset.design));
    tab.addEventListener("keydown", (event) => {
      let next = null;
      if (event.key === "ArrowRight") next = (i + 1) % tabs.length;
      if (event.key === "ArrowLeft") next = (i - 1 + tabs.length) % tabs.length;
      if (event.key === "Home") next = 0;
      if (event.key === "End") next = tabs.length - 1;
      if (next === null) return;
      event.preventDefault();
      tabs[next].focus();
      selectDesign(tabs[next].dataset.design);
    });
  });

  screenButtons.forEach((btn) => btn.addEventListener("click", () => selectScreen(btn.dataset.screen)));

  compareToggle.addEventListener("click", (event) => {
    event.stopPropagation();
    setCompareMenu(compareMenu.hidden);
  });
  compareClose.addEventListener("click", () => setCompareMenu(false));
  compareOptions.addEventListener("change", updateCompareControls);
  compareMenu.querySelectorAll("[data-compare-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const preset = btn.dataset.comparePreset;
      const keys = preset === "all" ? DESIGNS : preset === "new" ? ["d", "e", "f", "g", "h", "i"] : preset === "original" ? ["a", "b", "c"] : [];
      compareInputs.forEach((input) => { input.checked = keys.includes(input.value); });
      updateCompareControls();
    });
  });
  compareApply.addEventListener("click", () => {
    const keys = checkedKeys();
    if (keys.length < 2) return;
    state.compareKeys = keys;
    state.compare = true;
    state.mixMode = false;
    state.themeMode = false;
    setCompareMenu(false);
    setMixDialog(false);
    apply();
  });
  compareExit.addEventListener("click", () => {
    state.compare = false;
    setCompareMenu(false);
    apply();
  });

  mixToggle.addEventListener("click", (event) => {
    event.stopPropagation();
    setCompareMenu(false);
    setMixDialog(mixDialog.hidden);
  });
  mixEdit.addEventListener("click", () => setMixDialog(true));
  mixClose.addEventListener("click", () => setMixDialog(false));
  mixInputs.forEach((input) => {
    input.addEventListener("change", () => {
      const screen = input.dataset.mixScreen;
      if (input.checked) {
        mixInputs.forEach((other) => {
          if (other !== input && other.dataset.mixScreen === screen) other.checked = false;
        });
        state.mix[screen] = input.value;
      } else if (state.mix[screen] === input.value) {
        delete state.mix[screen];
      }
      state.mixMode = true;
      state.compare = false;
      state.mixStep = SCREENS.indexOf(screen);
      saveMix();
      updateMixControls();
      apply();
    });
  });
  mixDialog.querySelectorAll("[data-mix-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const preset = btn.dataset.mixPreset;
      let keys;
      if (preset === "clear") keys = {};
      else if (preset === "aurora") keys = Object.fromEntries(SCREENS.map((screen) => [screen, "a"]));
      else if (preset === "random") keys = Object.fromEntries(SCREENS.map((screen) => [screen, DESIGNS[Math.floor(Math.random() * DESIGNS.length)]]));
      else keys = { ...DEFAULT_MIX };
      state.mix = keys;
      state.mixMode = true;
      state.compare = false;
      mixInputs.forEach((input) => { input.checked = keys[input.dataset.mixScreen] === input.value; });
      saveMix();
      updateMixControls();
      apply();
    });
  });
  mixApply.addEventListener("click", () => {
    const current = SCREENS[state.mixStep];
    if (!state.mix[current]) return;
    saveMix();
    if (state.mixStep < SCREENS.length - 1) {
      goMixStep(state.mixStep + 1);
    } else {
      state.mixMode = true;
      state.compare = false;
      setMixDialog(false);
      apply();
    }
  });
  mixPrev.addEventListener("click", () => goMixStep(state.mixStep - 1));
  mixExit.addEventListener("click", () => {
    state.mixMode = false;
    setMixDialog(false);
    apply();
  });

  function activateTheme(design, appearance) {
    if (["e", "d", "i"].includes(design)) state.themeDesign = design;
    if (["dark", "light"].includes(appearance)) state.themeAppearance = appearance;
    state.themeMode = true;
    state.compare = false;
    state.mixMode = false;
    setMixDialog(false);
    setCompareMenu(false);
    apply();
  }
  themeDesignButtons.forEach((btn) => btn.addEventListener("click", () => activateTheme(btn.dataset.themeDesign, state.themeAppearance)));
  themeAppearanceButtons.forEach((btn) => btn.addEventListener("click", () => activateTheme(state.themeDesign, btn.dataset.themeAppearance)));

  document.querySelectorAll("[data-step]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const delta = Number(btn.dataset.step);
      const next = (SCREENS.indexOf(state.screen) + delta + SCREENS.length) % SCREENS.length;
      selectScreen(SCREENS[next]);
    });
  });

  document.addEventListener("click", (event) => {
    if (!event.target.closest("#compare-menu") && !event.target.closest("#compare-toggle")) setCompareMenu(false);
    if (event.target === mixDialog) setMixDialog(false);
    const toggle = event.target.closest("[data-menu-toggle]");
    if (toggle) {
      const app = toggle.closest(".c-app");
      setMenu(app, !app.classList.contains("menu-open"));
      return;
    }
    const go = event.target.closest("[data-go]");
    if (!go) return;
    const pane = go.closest(".concept-pane");
    if (state.compare && pane && DESIGNS.includes(pane.dataset.concept)) {
      state.design = pane.dataset.concept;
      state.compare = false;
    }
    selectScreen(go.dataset.go);
  });

  document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") return;
    setCompareMenu(false);
    setMixDialog(false);
    document.querySelectorAll(".c-app.menu-open").forEach((app) => setMenu(app, false));
  });

  window.addEventListener("hashchange", () => {
    readHash();
    apply();
  });

  readHash();
  syncMenuFromState();
  setMixDialog(false);
  apply();
})();
