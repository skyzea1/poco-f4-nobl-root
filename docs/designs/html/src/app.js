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
  const mixEdit = document.getElementById("mix-edit");
  const state = { design: "a", screen: "home", compare: false, compareKeys: [], mixMode: false, mix: { ...DEFAULT_MIX } };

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

  function mixChecked() {
    const picked = {};
    SCREENS.forEach((screen) => {
      const input = mixInputs.find((candidate) => candidate.dataset.mixScreen === screen && candidate.checked);
      if (input) picked[screen] = input.value;
    });
    return picked;
  }

  function updateMixControls() {
    const picked = mixChecked();
    const count = Object.keys(picked).length;
    mixApply.disabled = count !== SCREENS.length;
    mixApply.textContent = count === SCREENS.length ? (state.mixMode ? "Update my mix" : "Open my mix") : `${count} of 7 chosen`;
    mixExit.hidden = !state.mixMode;
    mixStatus.innerHTML = count === SCREENS.length ? `<b>7 / 7</b> screens ready` : `<b>${count} / 7</b> chosen — one per screen`;
    SCREENS.forEach((screen) => {
      const small = mixRows.querySelector(`[data-mix-row="${screen}"] [data-mix-picked]`);
      if (small) small.textContent = picked[screen] ? `${SHORT_NAMES[picked[screen]]} · ${tabs.find((t) => t.dataset.design === picked[screen]).querySelector("strong").textContent}` : "Needs a choice";
    });
  }

  function syncMixFromState() {
    mixInputs.forEach((input) => { input.checked = state.mix[input.dataset.mixScreen] === input.value; });
    updateMixControls();
  }

  function setMixDialog(open) {
    mixDialog.hidden = !open;
    mixToggle.setAttribute("aria-expanded", open ? "true" : "false");
    if (open) {
      syncMixFromState();
      const first = mixInputs.find((input) => input.checked) || mixInputs[0];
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
    root.style.setProperty("--active-accent", state.compare ? "#ece5d5" : state.mixMode ? ACCENTS[mixSource] : ACCENTS[state.design]);
    document.body?.classList.toggle("is-comparing", state.compare);
    stageEl.classList.toggle("is-compare", state.compare);
    stageEl.classList.toggle("is-mix", state.mixMode);

    tabs.forEach((tab) => {
      const active = !state.compare && !state.mixMode && tab.dataset.design === state.design;
      const picked = state.compare && state.compareKeys.includes(tab.dataset.design);
      tab.classList.toggle("is-active", active);
      tab.classList.toggle("is-compare-picked", picked);
      tab.setAttribute("aria-selected", active ? "true" : "false");
      tab.tabIndex = tab.dataset.design === state.design ? 0 : -1;
    });

    panes.forEach((pane) => {
      const visible = state.compare ? state.compareKeys.includes(pane.dataset.concept) : state.mixMode ? pane.dataset.concept === mixSource : pane.dataset.concept === state.design;
      pane.classList.toggle("is-active", state.mixMode ? pane.dataset.concept === mixSource : !state.compare && pane.dataset.concept === state.design);
      pane.hidden = !visible;
    });

    compareToggle.setAttribute("aria-pressed", state.compare ? "true" : "false");
    compareToggle.querySelector("strong").textContent = state.compare ? `Comparing ${state.compareKeys.length}` : "Compare designs";
    compareToggle.querySelector("small").textContent = state.compare ? "Edit selection" : "Pick any designs";
    mixToggle.setAttribute("aria-pressed", state.mixMode ? "true" : "false");
    mixToggle.querySelector("strong").textContent = state.mixMode ? "My Mix active" : "My Mix";
    mixToggle.querySelector("small").textContent = state.mixMode ? "Edit 7-screen mix" : "Customize every screen";
    mixBanner.hidden = !state.mixMode;
    if (state.mixMode) {
      const sourceName = tabs.find((tab) => tab.dataset.design === mixSource).querySelector("strong").textContent;
      mixBannerTitle.textContent = `${SCREEN_META[state.screen][0]} from ${sourceName}`;
      mixBannerSub.textContent = `Your hybrid preview · screen ${SCREEN_META[state.screen][1]} of 07 · ${Object.values(state.mix).length} screens assigned`;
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
      if (input.checked) {
        mixInputs.forEach((other) => {
          if (other !== input && other.dataset.mixScreen === input.dataset.mixScreen) other.checked = false;
        });
      }
      updateMixControls();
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
      mixInputs.forEach((input) => { input.checked = keys[input.dataset.mixScreen] === input.value; });
      updateMixControls();
    });
  });
  mixApply.addEventListener("click", () => {
    const picked = mixChecked();
    if (Object.keys(picked).length !== SCREENS.length) return;
    state.mix = picked;
    state.mixMode = true;
    state.compare = false;
    setCompareMenu(false);
    setMixDialog(false);
    apply();
  });
  mixExit.addEventListener("click", () => {
    state.mixMode = false;
    setMixDialog(false);
    apply();
  });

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
