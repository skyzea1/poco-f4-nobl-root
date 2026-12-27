#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.local/bin:$HOME/.blood-browser/bin:/usr/local/bin:$PATH"
PORT="${PREVIEW_PORT:-4173}"
OUT_DIR="${OUT_DIR:-design-qa/m3-redesign}"
mkdir -p "$OUT_DIR"

# Bind preview server to 0.0.0.0 for Codespaces/Daytona/E2B forwarding, inspect via private 127.0.0.1 loopback
python3 -m http.server "$PORT" --bind 0.0.0.0 --directory docs/designs/m3-redesign >/tmp/m3-preview-server.log 2>&1 &
SERVER_PID=$!
trap 'kill "$SERVER_PID" 2>/dev/null || true' EXIT

for _ in $(seq 1 30); do
  if curl -fsS "http://127.0.0.1:${PORT}/index.html" >/dev/null 2>&1; then break; fi
  sleep 0.2
done

AUDIT_JS='(() => {
  const vis = el => {
    if (!el) return false;
    const s = getComputedStyle(el);
    if (s.display === "none" || s.visibility === "hidden" || el.hidden) return false;
    const r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0;
  };
  const rect = el => {
    const r = el.getBoundingClientRect();
    return { l: Math.round(r.left), t: Math.round(r.top), r: Math.round(r.right), b: Math.round(r.bottom), w: Math.round(r.width), h: Math.round(r.height) };
  };
  const intersects = (a, b) => !(a.r <= b.l + 1 || a.l >= b.r - 1 || a.b <= b.t + 1 || a.t >= b.b - 1);

  const topBar = document.getElementById("top-app-bar");
  const bottomBar = document.getElementById("bottom-nav");
  const navRail = document.getElementById("nav-rail");
  const compactFab = document.getElementById("compact-fab");
  const railFab = document.querySelector("[data-canonical-fab=\"rail\"]");

  const bottomVisible = vis(bottomBar);
  const railVisible = vis(navRail);
  const visibleFabs = [compactFab, railFab].filter(vis);
  const visibleSearchTriggers = Array.from(document.querySelectorAll("#search-open-btn, #global-search-input")).filter(vis);
  const cards = Array.from(document.querySelectorAll(".m3-card, .m3-terminal")).filter(vis);

  const collisions = [];
  if (vis(topBar)) {
    const tr = rect(topBar);
    cards.forEach((c, i) => {
      const cr = rect(c);
      if (intersects(tr, cr)) collisions.push("topBar vs card#" + i);
    });
    if (railVisible && intersects(tr, rect(navRail))) collisions.push("topBar vs navRail");
  }
  if (railVisible) {
    const rr = rect(navRail);
    cards.forEach((c, i) => {
      if (intersects(rr, rect(c))) collisions.push("navRail vs card#" + i);
    });
  }
  if (bottomVisible && vis(compactFab) && intersects(rect(bottomBar), rect(compactFab))) {
    collisions.push("bottomBar vs compactFab");
  }

  return JSON.stringify({
    width: window.innerWidth,
    height: window.innerHeight,
    theme: document.documentElement.getAttribute("data-theme"),
    title: document.getElementById("top-bar-title")?.textContent?.trim(),
    bottomVisible,
    railVisible,
    singleNavPass: (bottomVisible ? 1 : 0) + (railVisible ? 1 : 0) === 1,
    visibleFabCount: visibleFabs.length,
    visibleSearchCount: visibleSearchTriggers.length,
    cardCount: cards.length,
    horizontalOverflow: document.documentElement.scrollWidth > window.innerWidth + 1,
    collisions,
    textSample: (document.getElementById("main-content")?.innerText || "").slice(0, 120)
  });
})()'

check_case() {
  local name="$1"
  local viewport="$2"
  local url="$3"
  local expected_nav="$4"
  local expected_theme="$5"
  local expected_text="$6"

  echo "=== Blood Browser check: ${name} (${viewport}) ==="
  local res
  res=$(blood-browser eval --viewport "$viewport" --script "$AUDIT_JS" "$url")
  echo "$res"
  python3 - "$name" "$res" "$expected_nav" "$expected_theme" "$expected_text" << 'PY'
import json, sys
name, raw, exp_nav, exp_theme, exp_text = sys.argv[1:6]
outer = json.loads(raw)
data = json.loads(outer) if isinstance(outer, str) else outer
assert data["singleNavPass"], f"{name}: both or neither nav visible: {data}"
if exp_nav == "bottom":
    assert data["bottomVisible"] and not data["railVisible"], f"{name}: expected bottom nav only"
else:
    assert data["railVisible"] and not data["bottomVisible"], f"{name}: expected rail nav only"
assert data["theme"] == exp_theme, f"{name}: expected theme {exp_theme}, got {data['theme']}"
assert data["visibleFabCount"] <= 1, f"{name}: duplicate FABs visible: {data['visibleFabCount']}"
assert data["visibleSearchCount"] == 1, f"{name}: expected 1 search trigger, got {data['visibleSearchCount']}"
assert not data["horizontalOverflow"], f"{name}: horizontal overflow detected"
assert len(data["collisions"]) == 0, f"{name}: collisions detected: {data['collisions']}"
assert exp_text.lower() in data["textSample"].lower(), f"{name}: expected DOM text '{exp_text}' missing in '{data['textSample']}'"
print(f"PASS: {name} (cards={data['cardCount']}, collisions=0, overflow=false, theme={data['theme']})")
PY
  blood-browser screenshot --viewport "$viewport" --full-page -o "${OUT_DIR}/${name}.png" "$url"
}

BASE="http://127.0.0.1:${PORT}/index.html"
check_case "mobile-session-dark"      "360x800"   "${BASE}?dest=session&theme=dark"      "bottom" "dark"  "Temporary root active"
check_case "mobile-session-light"     "360x800"   "${BASE}?dest=session&theme=light"     "bottom" "light" "Temporary root active"
check_case "mobile-diagnostics-dark"  "360x800"   "${BASE}?dest=diagnostics&theme=dark"  "bottom" "dark"  "Offline checks clear"
check_case "mobile-integrity-light"   "360x800"   "${BASE}?dest=diagnostics&tab=integrity&theme=light" "bottom" "light" "Hardware attestation verified"
check_case "tablet-history-dark"      "768x1024"  "${BASE}?dest=history&theme=dark"      "rail"   "dark"  "Observed reliability"
check_case "desktop-session-dark"     "1440x900"  "${BASE}?dest=session&theme=dark"      "rail"   "dark"  "Temporary root active"
check_case "desktop-diagnostics-light" "1440x900" "${BASE}?dest=diagnostics&theme=light" "rail"   "light" "Offline checks clear"
check_case "desktop-settings-dark"    "1600x900"  "${BASE}?dest=settings&theme=dark"     "rail"   "dark"  "Material You dynamic color"

echo "ALL BLOOD BROWSER M3 CHECKS PASSED! Screenshots saved to ${OUT_DIR}/"
ls -lh "$OUT_DIR"
