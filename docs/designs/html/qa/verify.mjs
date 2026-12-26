/*
 * RootMyPoco HTML design proposals — remote browser QA.
 * Runs only on the disposable GitHub Actions runner, never on the user's PC.
 * Produces screenshots plus a machine-readable report in design-qa/.
 */
import { chromium } from "playwright";
import fs from "node:fs/promises";
import path from "node:path";
import { pathToFileURL } from "node:url";

const root = process.cwd();
const pageUrl = pathToFileURL(path.join(root, "docs", "designs", "html", "index.html")).href;
const out = path.join(root, "design-qa");
const screenshots = path.join(out, "screens");
await fs.mkdir(screenshots, { recursive: true });

const designs = [
  { key: "a", name: "Aurora Command" },
  { key: "b", name: "Neon Pulse" },
  { key: "c", name: "Obsidian Calm" },
  { key: "d", name: "M3 Bloom" },
  { key: "e", name: "Liquid Glass" },
  { key: "f", name: "Fluent Mica" },
  { key: "g", name: "Glyph Matrix" },
  { key: "h", name: "Brick Pop" },
  { key: "i", name: "Soft Clay" },
];
const screens = ["home", "live", "checks", "integrity", "history", "settings", "recovery"];
const browserErrors = [];
const report = {
  target: "docs/designs/html/index.html",
  generatedAt: new Date().toISOString(),
  viewport: { width: 1440, height: 1180 },
  screens: {},
  interactions: {},
  mobile: {},
  browserErrors,
};

function record(group, name, pass, detail = {}) {
  report[group][name] = { pass: Boolean(pass), ...detail };
}

const browser = await chromium.launch({ headless: true });
const context = await browser.newContext({ viewport: { width: 1440, height: 1180 }, deviceScaleFactor: 1 });
const page = await context.newPage();
page.on("pageerror", (error) => browserErrors.push(`pageerror: ${error.message}`));
page.on("console", (message) => {
  if (message.type() === "error") browserErrors.push(`console: ${message.text()}`);
});
await page.goto(`${pageUrl}#a/home`, { waitUntil: "load" });
await page.waitForSelector("#concept-a.is-active");

/* ---------- All 21 screens: navigation, DOM fit and screenshots ---------- */
for (const design of designs) {
  for (const screen of screens) {
    const key = `${design.key}/${screen}`;
    await page.locator(`#tab-${design.key}`).click();
    await page.locator(`.screen-button[data-screen="${screen}"]`).click();
    await page.waitForFunction(
      ({ d, s }) => {
        const pane = document.querySelector(`#concept-${d}`);
        const app = pane?.querySelector(".app");
        return pane?.classList.contains("is-active") && app?.dataset.activeScreen === s;
      },
      { d: design.key, s: screen },
    );

    const activePanes = await page.locator(".concept-pane:visible").count();
    const visibleArticles = page.locator(`#concept-${design.key} .app article[data-screen]:visible`);
    const visibleCount = await visibleArticles.count();
    const visibleScreen = visibleCount === 1 ? await visibleArticles.getAttribute("data-screen") : null;
    const article = page.locator(`#concept-${design.key} .app article[data-screen="${screen}"]`);

    const metrics = await article.evaluate((el) => {
      const appRect = el.closest(".app").getBoundingClientRect();
      const rect = el.getBoundingClientRect();
      const style = getComputedStyle(el);
      let overflowRight = 0;
      let overflowLeft = 0;
      for (const node of el.querySelectorAll("*")) {
        const cs = getComputedStyle(node);
        if (cs.display === "none" || cs.visibility === "hidden" || Number(cs.opacity) === 0) continue;
        const r = node.getBoundingClientRect();
        if (r.width < 1 || r.height < 1) continue;
        overflowRight = Math.max(overflowRight, r.right - appRect.right);
        overflowLeft = Math.max(overflowLeft, appRect.left - r.left);
      }
      return {
        scrollHeight: el.scrollHeight,
        clientHeight: el.clientHeight,
        verticalOverflow: el.scrollHeight - el.clientHeight,
        scrollWidth: el.scrollWidth,
        clientWidth: el.clientWidth,
        horizontalOverflow: el.scrollWidth - el.clientWidth,
        renderedBottomGap: Math.round(rect.bottom - Math.max(...Array.from(el.children).filter((c) => getComputedStyle(c).display !== "none").map((c) => c.getBoundingClientRect().bottom))),
        overflowRight: Math.round(Math.max(0, overflowRight) * 10) / 10,
        overflowLeft: Math.round(Math.max(0, overflowLeft) * 10) / 10,
        fontFamily: style.fontFamily,
        padding: `${style.paddingTop} ${style.paddingRight} ${style.paddingBottom} ${style.paddingLeft}`,
      };
    });

    const pass = activePanes === 1 && visibleCount === 1 && visibleScreen === screen && metrics.verticalOverflow <= 1 && metrics.horizontalOverflow <= 1 && metrics.overflowRight <= 1 && metrics.overflowLeft <= 1;
    record("screens", key, pass, {
      activePanes,
      visibleArticles: visibleCount,
      visibleScreen,
      ...metrics,
      screenshot: `screens/${design.key}-${screen}-app.png`,
    });

    await page.screenshot({ path: path.join(screenshots, `${design.key}-${screen}-full.png`) });
    await page.locator(`#concept-${design.key} .app-shell`).screenshot({ path: path.join(screenshots, `${design.key}-${screen}-app.png`) });
  }
}

/* ---------- Keyboard tabs + screen stepper ---------- */
await page.locator("#tab-a").focus();
await page.keyboard.press("ArrowRight");
const keyboardB = await page.locator("#tab-b").getAttribute("aria-selected");
await page.keyboard.press("End");
const keyboardLast = await page.locator("#tab-i").getAttribute("aria-selected");
record("interactions", "tabKeyboardArrowAndEnd", keyboardB === "true" && keyboardLast === "true", { keyboardB, keyboardLast });

await page.locator("#tab-c").click();
await page.locator(".screen-button[data-screen='home']").click();
await page.locator(".screen-step [data-step='1']").click();
const stepperState = {
  position: await page.locator(".screen-position").textContent(),
  screen: await page.locator("#concept-c .app").getAttribute("data-active-screen"),
};
record("interactions", "screenStepperNext", stepperState.position === "02 / 07" && stepperState.screen === "live", stepperState);

/* ---------- In-app navigation: A rail, B dock + recovery band, C chapter menu ---------- */
await page.locator("#tab-a").click();
await page.locator("#concept-a .a-rail-btn[data-go='integrity']").click();
const aRail = await page.locator("#concept-a .app").getAttribute("data-active-screen");
record("interactions", "auroraVerticalRail", aRail === "integrity", { activeScreen: aRail });

await page.locator("#tab-b").click();
await page.locator("#concept-b .b-dock button[data-go='history']").click();
const bDock = await page.locator("#concept-b .app").getAttribute("data-active-screen");
await page.locator("#concept-b .b-run-band[data-go='recovery']").click();
const bRecovery = await page.locator("#concept-b .app").getAttribute("data-active-screen");
const bDockActive = await page.locator("#concept-b .b-dock button.is-active").getAttribute("data-go");
record("interactions", "neonDockAndRecovery", bDock === "history" && bRecovery === "recovery" && bDockActive === "history", { bDock, bRecovery, bDockActive });

await page.locator("#tab-c").click();
await page.locator("#concept-c .c-masthead [data-menu-toggle]").click();
const menuOpen = await page.locator("#concept-c .c-app").evaluate((el) => el.classList.contains("menu-open"));
const menuAriaOpen = await page.locator("#concept-c .c-menu").getAttribute("aria-hidden");
await page.screenshot({ path: path.join(screenshots, "c-contents-menu-full.png") });
await page.locator("#concept-c .c-menu").screenshot({ path: path.join(screenshots, "c-contents-menu-app.png") });
await page.locator("#concept-c .c-menu-item[data-go='settings']").click();
const cAfterMenu = {
  screen: await page.locator("#concept-c .app").getAttribute("data-active-screen"),
  open: await page.locator("#concept-c .c-app").evaluate((el) => el.classList.contains("menu-open")),
  aria: await page.locator("#concept-c .c-menu").getAttribute("aria-hidden"),
};
record("interactions", "calmContentsMenu", menuOpen && menuAriaOpen === "false" && cAfterMenu.screen === "settings" && !cAfterMenu.open && cAfterMenu.aria === "true", { menuOpen, menuAriaOpen, ...cAfterMenu });

await page.locator("#concept-c .c-masthead [data-menu-toggle]").click();
await page.keyboard.press("Escape");
const escapeClosed = await page.locator("#concept-c .c-app").evaluate((el) => !el.classList.contains("menu-open"));
record("interactions", "calmMenuEscape", escapeClosed, { escapeClosed });

await page.locator(".screen-button[data-screen='history']").click();
await page.locator("#concept-c .c-entry.warm .entry-arrow").click();
const cRecoveryFromHistory = await page.locator("#concept-c .app").getAttribute("data-active-screen");
record("interactions", "calmRecoveryFromJournal", cRecoveryFromHistory === "recovery", { activeScreen: cRecoveryFromHistory });

for (const key of ["d", "e", "f", "g", "h", "i"]) {
  await page.locator(`#tab-${key}`).click();
  await page.locator(`#concept-${key} [data-nav][data-go="history"]`).click();
  const active = await page.locator(`#concept-${key} .app`).getAttribute("data-active-screen");
  record("interactions", `direction${key.toUpperCase()}InAppNavigation`, active === "history", { activeScreen: active });
}

/* ---------- Bottom navigation geometry for A, C, F, G, H ---------- */
const bottomNavSelectors = { a: ".a-rail", c: ".c-bottom-nav", f: ".f-rail", g: ".g-tabs", h: ".h-tabs" };
const bottomNavResults = {};
for (const [key, selector] of Object.entries(bottomNavSelectors)) {
  await page.locator(`#tab-${key}`).click();
  await page.locator(".screen-button[data-screen='home']").click();
  bottomNavResults[key] = await page.locator(`#concept-${key} .app`).evaluate((app, navSelector) => {
    const appRect = app.getBoundingClientRect();
    const nav = app.querySelector(navSelector);
    const rect = nav?.getBoundingClientRect();
    const buttons = nav ? Array.from(nav.querySelectorAll("button")).filter((button) => button.getBoundingClientRect().height > 0) : [];
    const pass = Boolean(rect) && rect.height > 30 && rect.width > appRect.width * 0.9 && rect.top >= appRect.top + appRect.height * 0.8 && rect.bottom <= appRect.bottom + 1 && buttons.length >= 5 && buttons.every((button) => button.getBoundingClientRect().height > 20);
    return { pass, nav: navSelector, buttons: buttons.length, top: rect ? Math.round(rect.top - appRect.top) : null, bottom: rect ? Math.round(appRect.bottom - rect.bottom) : null, width: rect ? Math.round(rect.width) : null };
  }, selector);
}
record("interactions", "bottomNavigationControls", Object.values(bottomNavResults).every((result) => result.pass), bottomNavResults);

/* ---------- Custom comparison chooser ---------- */
await page.locator("#tab-a").click();
await page.locator(".screen-button[data-screen='checks']").click();
await page.locator("#compare-toggle").click();
await page.setViewportSize({ width: 1600, height: 1180 });
const chooserOpen = await page.locator("#compare-menu").isVisible();
const chooserOptions = await page.locator("#compare-options input[data-compare-key]").count();
const chooserInitialChecked = await page.locator("#compare-options input:checked").count();
const chooserInitialDisabled = await page.locator("#compare-apply").isDisabled();
for (const key of ["a", "c", "e"]) await page.locator(`.compare-option:has(input[value='${key}']) .compare-option-ui`).click();
const chooserThreeLabel = await page.locator("#compare-apply").textContent();
await page.screenshot({ path: path.join(screenshots, "compare-chooser-three-selected-1600.png") });
await page.locator("#compare-apply").click();
await page.waitForFunction(() => document.querySelector(".review-stage")?.classList.contains("is-compare"));
const compareVisible = await page.locator(".concept-pane:visible").count();
const comparePicked = await page.locator(".review-tab.is-compare-picked").evaluateAll((els) => els.map((el) => el.dataset.design));
const compareScreens = await page.locator(".app[data-app]").evaluateAll((apps) => apps.map((app) => app.dataset.activeScreen));
const comparePressed = await page.locator("#compare-toggle").getAttribute("aria-pressed");
const compareLabel = await page.locator("#compare-toggle strong").textContent();
await page.waitForTimeout(250);
await page.screenshot({ path: path.join(screenshots, "compare-custom-ace-checks-1600.png") });
await page.locator(".screen-button[data-screen='live']").click();
await page.waitForTimeout(300);
const compareLiveScreens = await page.locator(".app[data-app]").evaluateAll((apps) => apps.map((app) => app.dataset.activeScreen));
const compareActiveButton = await page.locator(".screen-button.is-active").getAttribute("data-screen");
await page.screenshot({ path: path.join(screenshots, "compare-custom-ace-live-1600.png") });
record("interactions", "customCompareChooser", chooserOpen && chooserOptions === 9 && chooserInitialChecked === 0 && chooserInitialDisabled && chooserThreeLabel === "Compare 3 selected" && comparePressed === "true" && compareVisible === 3 && comparePicked.join(",") === "a,c,e" && compareLabel === "Comparing 3" && compareScreens.every((s) => s === "checks") && compareLiveScreens.every((s) => s === "live") && compareActiveButton === "live", { chooserOpen, chooserOptions, chooserInitialChecked, chooserInitialDisabled, chooserThreeLabel, compareVisible, comparePicked, compareLabel, comparePressed, compareScreens, compareLiveScreens, compareActiveButton });

/* Edit the selection: presets New six -> All nine, then exit */
await page.locator("#compare-toggle").click();
const checkedOnReopen = await page.locator("#compare-options input:checked").count();
const exitVisibleWhileComparing = await page.locator("#compare-exit").isVisible();
await page.locator("[data-compare-preset='new']").click();
const newSixCount = await page.locator("#compare-options input:checked").count();
const newSixLabel = await page.locator("#compare-apply").textContent();
await page.locator("[data-compare-preset='all']").click();
const allNineLabel = await page.locator("#compare-apply").textContent();
await page.locator("#compare-apply").click();
await page.waitForFunction(() => document.querySelectorAll(".concept-pane:not([hidden])").length === 9);
const allNineVisible = await page.locator(".concept-pane:visible").count();
const allNinePicked = await page.locator(".review-tab.is-compare-picked").count();
record("interactions", "editCompareSelection", checkedOnReopen === 3 && exitVisibleWhileComparing && newSixCount === 6 && newSixLabel === "Compare 6 selected" && allNineLabel === "Compare 9 selected" && allNineVisible === 9 && allNinePicked === 9, { checkedOnReopen, exitVisibleWhileComparing, newSixCount, newSixLabel, allNineLabel, allNineVisible, allNinePicked });
await page.setViewportSize({ width: 4200, height: 1180 });
await page.waitForTimeout(250);
await page.screenshot({ path: path.join(screenshots, "compare-all-nine-live-4200.png") });
await page.setViewportSize({ width: 1600, height: 1180 });
await page.locator("#compare-toggle").click();
await page.locator("#compare-exit").click();
const exitedCompare = await page.locator(".review-stage").evaluate((el) => !el.classList.contains("is-compare"));
const returnedDesign = await page.locator("#tab-a").getAttribute("aria-selected");
record("interactions", "exitCompareReturnsToDesign", exitedCompare && returnedDesign === "true", { exitedCompare, returnedDesign });
await page.setViewportSize({ width: 1440, height: 1180 });

/* ---------- My Mix Studio: autosaving step-by-step customizer ---------- */
await page.locator(".screen-button[data-screen='home']").click();
await page.locator("#mix-toggle").click();
await page.waitForFunction(() => document.querySelector(".review-stage")?.classList.contains("is-mix"));
const mixOpen = await page.locator("#mix-dialog").isVisible();
const mixInputsCount = await page.locator("#mix-rows input[data-mix-screen]").count();
const mixDefaultChecked = await page.locator("#mix-rows input:checked").count();
const mixStepButtons = await page.locator("#mix-stepper .mix-step-btn").count();
const mixStepOneKicker = await page.locator("#mix-kicker").textContent();
const mixCurrentRows = await page.locator("#mix-rows .mix-row.is-current").count();
const mixCurrentRow = await page.locator("#mix-rows .mix-row.is-current").getAttribute("data-mix-row");
const mixStudioLayout = await page.locator("#mix-dialog .mix-dialog").evaluate((dialog) => {
  const d = dialog.getBoundingClientRect();
  const phone = [...document.querySelectorAll(".concept-pane")].find((pane) => !pane.hidden)?.querySelector(".app-shell").getBoundingClientRect();
  return { dialogLeft: Math.round(d.left), phoneRight: Math.round(phone.right), sideBySide: d.left >= phone.right };
});
await page.screenshot({ path: path.join(screenshots, "mix-studio-step1-home-1440.png") });
record("interactions", "mixStudioOpensAtStep1", mixOpen && mixInputsCount === 63 && mixDefaultChecked === 7 && mixStepButtons === 7 && mixStepOneKicker.includes("Step 1 of 7") && mixStepOneKicker.includes("Home") && mixCurrentRows === 1 && mixCurrentRow === "home" && mixStudioLayout.sideBySide, { mixOpen, mixInputsCount, mixDefaultChecked, mixStepButtons, mixStepOneKicker, mixCurrentRows, mixCurrentRow, mixStudioLayout });

/* Choose Home -> Neon; autosaves immediately and updates live preview */
await page.locator(".mix-choice:has(input[data-mix-screen='home'][value='b']) .mix-choice-ui").click();
await page.waitForTimeout(120);
const mixHomeChecked = await page.locator("#mix-rows input[data-mix-screen='home']:checked").inputValue();
const mixHomeCheckedCount = await page.locator("#mix-rows input[data-mix-screen='home']:checked").count();
const mixSavedStatus1 = await page.locator("#mix-status").textContent();
const mixBanner1 = await page.locator("#mix-banner-title").textContent();
const mixPane1 = await page.locator(".concept-pane:visible").getAttribute("id");
const mixHash1 = await page.evaluate(() => location.hash);
const mixNextLabel = await page.locator("#mix-apply").textContent();
record("interactions", "mixStep1AutosaveHome", mixHomeChecked === "b" && mixHomeCheckedCount === 1 && mixSavedStatus1.includes("Saved") && mixSavedStatus1.includes("Neon Pulse") && mixBanner1 === "Home from Neon Pulse" && mixPane1 === "concept-b" && mixHash1 === "#mix/b,e,f,g,h,i,c/home" && mixNextLabel === "Save & next: Live Root →", { mixHomeChecked, mixHomeCheckedCount, mixSavedStatus1, mixBanner1, mixPane1, mixHash1, mixNextLabel });

/* Save & next advances to step 2 with live preview of the saved first choice retained */
await page.locator("#mix-apply").click();
await page.waitForTimeout(160);
const mixStepTwoKicker = await page.locator("#mix-kicker").textContent();
const mixStepTwoRow = await page.locator("#mix-rows .mix-row.is-current").getAttribute("data-mix-row");
const mixBanner2 = await page.locator("#mix-banner-title").textContent();
const mixVisible2 = await page.locator(".concept-pane:visible").getAttribute("id");
const mixHomeStill = await page.locator("#mix-rows input[data-mix-screen='home']:checked").inputValue();
await page.screenshot({ path: path.join(screenshots, "mix-studio-step2-live-1440.png") });
record("interactions", "mixAdvancesToStep2AndKeepsHome", mixStepTwoKicker.includes("Step 2 of 7") && mixStepTwoKicker.includes("Live Root") && mixStepTwoRow === "live" && mixBanner2 === "Live Root from Liquid Glass" && mixVisible2 === "concept-e" && mixHomeStill === "b", { mixStepTwoKicker, mixStepTwoRow, mixBanner2, mixVisible2, mixHomeStill });

/* Customize step 2 -> Soft Clay, preview updates; Back returns to saved Home */
await page.locator(".mix-choice:has(input[data-mix-screen='live'][value='i']) .mix-choice-ui").click();
await page.waitForTimeout(120);
const mixLiveSaved = await page.locator("#mix-rows input[data-mix-screen='live']:checked").inputValue();
const mixBannerLiveClay = await page.locator("#mix-banner-title").textContent();
const mixPaneLiveClay = await page.locator(".concept-pane:visible").getAttribute("id");
const mixHashLive = await page.evaluate(() => location.hash);
await page.locator("#mix-prev").click();
await page.waitForTimeout(100);
const mixBackStep = await page.locator("#mix-kicker").textContent();
const mixBackPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixBackBanner = await page.locator("#mix-banner-title").textContent();
record("interactions", "mixStep2AutosaveAndBack", mixLiveSaved === "i" && mixBannerLiveClay === "Live Root from Soft Clay" && mixPaneLiveClay === "concept-i" && mixHashLive === "#mix/b,i,f,g,h,i,c/live" && mixBackStep.includes("Step 1 of 7") && mixBackPane === "concept-b" && mixBackBanner === "Home from Neon Pulse", { mixLiveSaved, mixBannerLiveClay, mixPaneLiveClay, mixHashLive, mixBackStep, mixBackPane, mixBackBanner });

/* Persistence: close/reopen stays on current saved step; reload restores saved mix from localStorage */
await page.locator("#mix-close").click();
const mixStillActive = await page.locator(".review-stage").evaluate((el) => el.classList.contains("is-mix"));
await page.locator("#mix-edit").click();
const mixReopenKicker = await page.locator("#mix-kicker").textContent();
const mixReopenHome = await page.locator("#mix-rows input[data-mix-screen='home']:checked").inputValue();
const mixReopenLive = await page.locator("#mix-rows input[data-mix-screen='live']:checked").inputValue();
await page.locator("#mix-close").click();
await page.reload({ waitUntil: "load" });
await page.waitForSelector(".review-stage.is-mix");
await page.locator("#mix-edit").click();
const mixReloadHome = await page.locator("#mix-rows input[data-mix-screen='home']:checked").inputValue();
const mixReloadLive = await page.locator("#mix-rows input[data-mix-screen='live']:checked").inputValue();
record("interactions", "mixAutosavePersistsAcrossReopenAndReload", mixStillActive && mixReopenKicker.includes("Step 1 of 7") && mixReopenHome === "b" && mixReopenLive === "i" && mixReloadHome === "b" && mixReloadLive === "i", { mixStillActive, mixReopenKicker, mixReopenHome, mixReopenLive, mixReloadHome, mixReloadLive });

/* Preset aurora updates all saved choices; jump to step 7 and finish */
await page.locator("[data-mix-preset='aurora']").click();
await page.waitForTimeout(120);
const mixAuroraChecked = await page.locator("#mix-rows input:checked").count();
const mixAuroraValues = await page.locator("#mix-rows input:checked").evaluateAll((els) => [...new Set(els.map((el) => el.value))]);
await page.locator("#mix-stepper [data-mix-step='recovery']").click();
await page.waitForTimeout(120);
const mixStepSevenKicker = await page.locator("#mix-kicker").textContent();
const mixFinishLabel = await page.locator("#mix-apply").textContent();
const mixStepSevenBanner = await page.locator("#mix-banner-title").textContent();
await page.locator("#mix-apply").click();
await page.waitForFunction(() => document.querySelector("#mix-dialog")?.hidden === true);
const mixFinishedActive = await page.locator(".review-stage").evaluate((el) => el.classList.contains("is-mix"));
const mixFinishedPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixFinishedScreen = await page.locator(".concept-pane:visible .app").getAttribute("data-active-screen");
const mixFinishedHash = await page.evaluate(() => location.hash);
record("interactions", "mixPresetJumpAndFinish", mixAuroraChecked === 7 && mixAuroraValues.join(",") === "a" && mixStepSevenKicker.includes("Step 7 of 7") && mixStepSevenKicker.includes("Recovery") && mixFinishLabel === "Finish & view mix ✓" && mixStepSevenBanner === "Recovery from Aurora Command" && mixFinishedActive && mixFinishedPane === "concept-a" && mixFinishedScreen === "recovery" && mixFinishedHash === "#mix/a,a,a,a,a,a,a/recovery", { mixAuroraChecked, mixAuroraValues, mixStepSevenKicker, mixFinishLabel, mixStepSevenBanner, mixFinishedActive, mixFinishedPane, mixFinishedScreen, mixFinishedHash });

/* Restore Example mix so Checks comes from Fluent and History from Brick, then test hybrid navigation */
await page.locator("#mix-toggle").click();
await page.locator("[data-mix-preset='example']").click();
await page.waitForTimeout(120);
await page.locator("#mix-apply").click();
await page.waitForFunction(() => document.querySelector("#mix-dialog")?.hidden === true);
await page.locator(".screen-button[data-screen='checks']").click();
const mixChecksPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixChecksBanner = await page.locator("#mix-banner-title").textContent();
await page.locator("#concept-f [data-nav][data-go='history']").click();
const mixHistoryPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixHistoryBanner = await page.locator("#mix-banner-title").textContent();
await page.screenshot({ path: path.join(screenshots, "mix-hybrid-history-from-brick-1440.png") });
record("interactions", "mixHybridNavigation", mixChecksPane === "concept-f" && mixChecksBanner === "Checks from Fluent Mica" && mixHistoryPane === "concept-h" && mixHistoryBanner === "History from Brick Pop", { mixChecksPane, mixChecksBanner, mixHistoryPane, mixHistoryBanner });

/* Exit My Mix returns to a normal direction */
await page.locator("#mix-toggle").click();
await page.locator("#mix-exit").click();
const mixExited = await page.locator(".review-stage").evaluate((el) => !el.classList.contains("is-mix"));
const mixBannerHidden = await page.locator("#mix-banner").isHidden();
record("interactions", "mixExitReturnsToDirection", mixExited && mixBannerHidden, { mixExited, mixBannerHidden });
await page.locator("#tab-a").click();
await page.locator(".screen-button[data-screen='home']").click();

/* ---------- Final Edition: standardized version of the user's selected mix ---------- */
const finalExpected = { home: "i", live: "e", checks: "d", integrity: "d", history: "i", settings: "d", recovery: "e" };
const finalResults = {};
await page.goto(`${pageUrl}#mix/i,e,d,d,i,d,e/recovery`, { waitUntil: "load" });
await page.waitForSelector("body.is-final");
await page.waitForTimeout(180);
for (const screen of screens) {
  await page.locator(`.screen-button[data-screen='${screen}']`).click();
  const expectedPane = `concept-${finalExpected[screen]}`;
  await page.waitForFunction(({ paneId, screenName }) => {
    const visible = [...document.querySelectorAll(".concept-pane")].find((pane) => !pane.hidden);
    return document.body.classList.contains("is-final") && visible?.id === paneId && visible.querySelector(".app")?.dataset.activeScreen === screenName;
  }, { paneId: expectedPane, screenName: screen });
  await page.waitForTimeout(120);
  const pane = await page.locator(".concept-pane:visible").getAttribute("id");
  const source = await page.locator(".concept-pane:visible .app").getAttribute("data-app");
  const article = page.locator(".concept-pane:visible .app article[data-screen]:visible");
  const metrics = await article.evaluate((el) => {
    const appRect = el.closest(".app").getBoundingClientRect();
    let overflowRight = 0;
    for (const node of el.querySelectorAll("*")) {
      const cs = getComputedStyle(node);
      if (cs.display === "none" || cs.visibility === "hidden" || Number(cs.opacity) === 0) continue;
      const r = node.getBoundingClientRect();
      if (r.width < 1 || r.height < 1) continue;
      overflowRight = Math.max(overflowRight, r.right - appRect.right);
    }
    return { verticalOverflow: el.scrollHeight - el.clientHeight, horizontalOverflow: el.scrollWidth - el.clientWidth, overflowRight: Math.round(Math.max(0, overflowRight) * 10) / 10 };
  });
  const banner = await page.locator("#mix-banner-title").textContent();
  const sourceNames = { d: "M3 Bloom", e: "Liquid Glass", i: "Soft Clay" };
  const screenNames = { home: "Home", live: "Live Root", checks: "Checks", integrity: "Integrity", history: "History", settings: "Settings", recovery: "Recovery" };
  const pass = pane === expectedPane && source === finalExpected[screen] && metrics.verticalOverflow <= 1 && metrics.horizontalOverflow <= 1 && metrics.overflowRight <= 1 && banner === `Final Edition · ${screenNames[screen]} from ${sourceNames[source]}`;
  finalResults[screen] = { pass, pane, source, banner, ...metrics };
  await page.locator(".concept-pane:visible .app-shell").screenshot({ path: path.join(screenshots, `final-${screen}-app.png`) });
}
const finalLabel = await page.locator("#mix-toggle strong").textContent();
const finalSub = await page.locator("#mix-toggle small").textContent();
const finalTitle = await page.title();
record("interactions", "finalStandardizedMix", Object.values(finalResults).every((r) => r.pass) && finalLabel === "Final Edition" && finalSub === "Standardized selected mix" && finalTitle.includes("Final Edition"), { screens: finalResults, finalLabel, finalSub, finalTitle });

/* ---------- Final Themes: six appearance-only skins over the frozen Final Edition layout ---------- */
const finalThemes = [{ key: "e", name: "Liquid Glass" }, { key: "d", name: "M3 Bloom" }, { key: "i", name: "Soft Clay" }];
const themeAppearances = ["dark", "light"];
const layoutStyleKeys = ["fontFamily", "fontSize", "fontWeight", "fontStyle", "lineHeight", "letterSpacing", "textTransform", "whiteSpace", "textAlign", "display", "position", "flexDirection", "justifyContent", "alignItems", "gap", "gridTemplateColumns", "gridTemplateRows", "paddingTop", "paddingRight", "paddingBottom", "paddingLeft", "marginTop", "marginRight", "marginBottom", "marginLeft", "borderTopWidth", "borderRightWidth", "borderBottomWidth", "borderLeftWidth", "borderTopLeftRadius", "borderTopRightRadius", "borderBottomRightRadius", "borderBottomLeftRadius", "boxSizing", "transform", "transformOrigin"];

async function captureFrozenLayout(source, screen) {
  const article = page.locator(`#concept-${source} .app article[data-screen="${screen}"]`);
  return await article.evaluate((el, styleKeys) => {
    const round = (value) => Math.round(value * 100) / 100;
    const pack = (root, origin) => [root, ...root.querySelectorAll("*")].map((node) => {
      const cs = getComputedStyle(node);
      const r = node.getBoundingClientRect();
      /* Class names are deliberately excluded: appearance selection toggles the .on state of Dark/Light labels. Geometry, typography and text are compared instead. */
      const item = { tag: node.tagName, x: round(r.left - origin.left), y: round(r.top - origin.top), w: round(r.width), h: round(r.height) };
      for (const key of styleKeys) item[key] = cs[key];
      return item;
    });
    const app = el.closest(".app");
    const articleRect = el.getBoundingClientRect();
    const appRect = app.getBoundingClientRect();
    const dock = app.querySelector(".d-nav,.e-dock,.i-dock");
    return { source: app.dataset.app, screen: el.dataset.screen, text: el.textContent.replace(/\s+/g, " ").trim(), article: pack(el, articleRect), dock: dock ? pack(dock, appRect) : [] };
  }, layoutStyleKeys);
}

function frozenLayoutDifferences(base, current) {
  const first = [];
  let total = 0;
  const mismatch = (part, index, property, expected, actual) => {
    total += 1;
    if (first.length < 10) first.push({ part, index, property, expected, actual });
  };
  if (base.source !== current.source) mismatch("app", 0, "source", base.source, current.source);
  if (base.screen !== current.screen) mismatch("app", 0, "screen", base.screen, current.screen);
  if (base.text !== current.text) mismatch("article", 0, "textContent", base.text.slice(0, 120), current.text.slice(0, 120));
  for (const part of ["article", "dock"]) {
    if (base[part].length !== current[part].length) mismatch(part, 0, "nodeCount", base[part].length, current[part].length);
    const count = Math.min(base[part].length, current[part].length);
    for (let i = 0; i < count; i += 1) {
      for (const key of Object.keys(base[part][i])) {
        const expected = base[part][i][key]; const actual = current[part][i]?.[key];
        if (["x", "y", "w", "h"].includes(key)) {
          if (typeof actual !== "number" || Math.abs(expected - actual) > 0.06) mismatch(part, i, key, expected, actual);
        } else if (expected !== actual) mismatch(part, i, key, expected, actual);
      }
    }
  }
  return { total, first };
}

/* 1. Freeze the approved Final Edition as the geometry, typography and content baseline. */
const frozenBaseline = {};
await page.goto(`${pageUrl}#mix/i,e,d,d,i,d,e/recovery`, { waitUntil: "load" });
await page.waitForSelector("body.is-final");
await page.waitForTimeout(180);
for (const screen of screens) {
  await page.locator(`.screen-button[data-screen='${screen}']`).click();
  await page.waitForFunction(({ paneId, screenName }) => {
    const visible = [...document.querySelectorAll(".concept-pane")].find((pane) => !pane.hidden);
    return document.body.classList.contains("is-final") && !document.body.classList.contains("theme-mode") && visible?.id === paneId && visible.querySelector(".app")?.dataset.activeScreen === screenName;
  }, { paneId: `concept-${finalExpected[screen]}`, screenName: screen });
  await page.waitForTimeout(110);
  frozenBaseline[screen] = await captureFrozenLayout(finalExpected[screen], screen);
}
const baselineSummary = Object.fromEntries(screens.map((screen) => [screen, { source: frozenBaseline[screen].source, articleNodes: frozenBaseline[screen].article.length, dockNodes: frozenBaseline[screen].dock.length, textLength: frozenBaseline[screen].text.length }]));
record("interactions", "finalEditionFrozenBaseline", screens.every((screen) => frozenBaseline[screen].source === finalExpected[screen] && frozenBaseline[screen].article.length > 10 && frozenBaseline[screen].dock.length > 5), { screens: baselineSummary });

/* 2. Every direction/appearance must render the same Final Edition pane with identical content and geometry. */
const themeColors = {};
const themePaint = {};
for (const theme of finalThemes) {
  for (const appearance of themeAppearances) {
    await page.goto(`${pageUrl}#theme/${theme.key}/${appearance}/home`, { waitUntil: "load" });
    await page.waitForFunction(({ key, mode }) => document.body.classList.contains("theme-mode") && document.body.classList.contains(`theme-${key}`) && document.body.classList.contains(`theme-${mode}`), { key: theme.key, mode: appearance });
    await page.waitForTimeout(160);
    const results = {};
    for (const screen of screens) {
      const source = finalExpected[screen];
      await page.locator(`.screen-button[data-screen='${screen}']`).click();
      await page.waitForFunction(({ paneId, screenName }) => {
        const visible = [...document.querySelectorAll(".concept-pane")].find((pane) => !pane.hidden);
        return document.querySelector(".review-stage")?.classList.contains("is-theme") && visible?.id === paneId && visible.querySelector(".app")?.dataset.activeScreen === screenName;
      }, { paneId: `concept-${source}`, screenName: screen });
      await page.waitForTimeout(110);
      const article = page.locator(`#concept-${source} .app article[data-screen="${screen}"]`);
      const metrics = await article.evaluate((el) => {
        const appRect = el.closest(".app").getBoundingClientRect();
        let overflowRight = 0;
        for (const node of el.querySelectorAll("*")) {
          const cs = getComputedStyle(node);
          if (cs.display === "none" || cs.visibility === "hidden" || Number(cs.opacity) === 0) continue;
          const r = node.getBoundingClientRect();
          if (r.width < 1 || r.height < 1) continue;
          overflowRight = Math.max(overflowRight, r.right - appRect.right);
        }
        return { verticalOverflow: el.scrollHeight - el.clientHeight, horizontalOverflow: el.scrollWidth - el.clientWidth, overflowRight: Math.round(Math.max(0, overflowRight) * 10) / 10, scrollHeight: el.scrollHeight, clientHeight: el.clientHeight, scrollWidth: el.scrollWidth, clientWidth: el.clientWidth };
      });
      const snapshot = await captureFrozenLayout(source, screen);
      const differences = frozenLayoutDifferences(frozenBaseline[screen], snapshot);
      const visiblePane = await page.locator(".concept-pane:not([hidden])").getAttribute("id");
      const paint = await article.evaluate((el) => { const app = el.closest(".app"); const cs = getComputedStyle(app); const title = el.querySelector(".d-title,.e-title,.i-title"); return { appText: cs.color, appBackground: cs.backgroundImage !== "none" ? cs.backgroundImage : cs.backgroundColor, titleColor: title ? getComputedStyle(title).color : null, titleFont: title ? getComputedStyle(title).fontFamily : null }; });
      let settingsSelection = null;
      if (screen === "settings") settingsSelection = await page.locator('#concept-d .app article[data-screen="settings"] .d-segment span.on').textContent();
      const layoutPass = differences.total === 0 && snapshot.source === source && visiblePane === `concept-${source}`;
      const pass = layoutPass && metrics.verticalOverflow <= 1 && metrics.horizontalOverflow <= 1 && metrics.overflowRight <= 1 && (screen !== "settings" || settingsSelection === appearance.toUpperCase());
      results[screen] = { pass, source: snapshot.source, visiblePane, settingsSelection, ...metrics, paint, layout: { pass: layoutPass, textMatches: frozenBaseline[screen].text === snapshot.text, comparedNodes: frozenBaseline[screen].article.length + frozenBaseline[screen].dock.length, differences: differences.total, firstDifferences: differences.first } };
      await page.locator(`#concept-${source} .app-shell`).screenshot({ path: path.join(screenshots, `theme-${theme.key}-${appearance}-${screen}-app.png`) });
    }
    const modeKey = `${theme.key}/${appearance}`;
    themePaint[modeKey] = results.recovery.paint;
    themeColors[modeKey] = results.recovery.paint.appText;
    const toolbarVisible = await page.locator("#theme-toolbar").isVisible();
    const activeTheme = await page.locator("[data-theme-design][aria-pressed='true']").getAttribute("data-theme-design");
    const activeAppearance = await page.locator("[data-theme-appearance][aria-pressed='true']").getAttribute("data-theme-appearance");
    const title = await page.title();
    record("interactions", `finalTheme-${theme.key}-${appearance}`, Object.values(results).every((r) => r.pass) && toolbarVisible && activeTheme === theme.key && activeAppearance === appearance && title.includes(theme.name) && title.includes(appearance === "dark" ? "Dark" : "Light"), { screens: results, toolbarVisible, activeTheme, activeAppearance, title, architecture: "appearance-only over Final Edition" });
  }
}
const distinctModes = finalThemes.every((theme) => themeColors[`${theme.key}/dark`] !== themeColors[`${theme.key}/light`]);
record("interactions", "finalThemeAppearancePalettesDistinct", distinctModes, { themeColors });
const paintSignatures = Object.values(themePaint).map((paint) => JSON.stringify(paint));
record("interactions", "finalThemePaintSignaturesDistinct", new Set(paintSignatures).size === 6, { themePaint });

/* Toolbar switching must change paint only: the visible pane stays on the Final Edition source for Home. */
await page.goto(`${pageUrl}#theme/e/dark/home`, { waitUntil: "load" });
await page.waitForSelector("body.theme-mode.theme-e.theme-dark");
const visibleThemeHome = () => page.evaluate(() => ({ hash: location.hash, visible: [...document.querySelectorAll(".concept-pane")].find((pane) => !pane.hidden)?.id, source: [...document.querySelectorAll(".concept-pane")].find((pane) => !pane.hidden)?.querySelector(".app")?.dataset.app }));
const initialGlassHome = await visibleThemeHome();
await page.locator("[data-theme-design='d']").click();
await page.waitForSelector("body.theme-mode.theme-d.theme-dark");
const switchToBloom = await visibleThemeHome();
await page.locator("[data-theme-appearance='light']").click();
await page.waitForSelector("body.theme-mode.theme-d.theme-light");
const switchToLight = await visibleThemeHome();
await page.locator("[data-theme-design='i']").click();
await page.locator("[data-theme-appearance='dark']").click();
await page.waitForSelector("body.theme-mode.theme-i.theme-dark");
const switchToClay = await visibleThemeHome();
record("interactions", "finalThemeToolbarSwitching", initialGlassHome.hash === "#theme/e/dark/home" && switchToBloom.hash === "#theme/d/dark/home" && switchToLight.hash === "#theme/d/light/home" && switchToClay.hash === "#theme/i/dark/home" && [initialGlassHome, switchToBloom, switchToLight, switchToClay].every((state) => state.visible === "concept-i" && state.source === "i"), { initialGlassHome, switchToBloom, switchToLight, switchToClay });

/* ---------- Deep link + mobile smoke tests ---------- */
const deep = await context.newPage();
await deep.goto(`${pageUrl}#compare/a,d,i/integrity`, { waitUntil: "load" });
await deep.waitForSelector(".review-stage.is-compare");
const deepState = await deep.locator(".app[data-app]").evaluateAll((apps) => apps.map((app) => app.dataset.activeScreen));
const deepVisible = await deep.locator(".concept-pane:visible").count();
const deepPicked = await deep.locator(".review-tab.is-compare-picked").evaluateAll((els) => els.map((el) => el.dataset.design));
record("interactions", "deepLinkCustomComparison", deepVisible === 3 && deepPicked.join(",") === "a,d,i" && deepState.every((s) => s === "integrity"), { deepVisible, deepPicked, deepState });
await deep.goto(`${pageUrl}#mix/a,i,f,d,h,e,c/checks`, { waitUntil: "load" });
await deep.waitForSelector(".review-stage.is-mix");
const deepMixPane = await deep.locator(".concept-pane:visible").getAttribute("id");
const deepMixScreen = await deep.locator(".concept-pane:visible .app").getAttribute("data-active-screen");
const deepMixBanner = await deep.locator("#mix-banner-title").textContent();
record("interactions", "deepLinkMyMix", deepMixPane === "concept-f" && deepMixScreen === "checks" && deepMixBanner === "Checks from Fluent Mica", { deepMixPane, deepMixScreen, deepMixBanner });
await deep.close();

const mobileContext = await browser.newContext({ viewport: { width: 390, height: 900 }, deviceScaleFactor: 1 });
const mobile = await mobileContext.newPage();
mobile.on("pageerror", (error) => browserErrors.push(`mobile pageerror: ${error.message}`));
mobile.on("console", (message) => {
  if (message.type() === "error") browserErrors.push(`mobile console: ${message.text()}`);
});
for (const design of designs) {
  await mobile.goto(`${pageUrl}#${design.key}/home`, { waitUntil: "load" });
  await mobile.waitForSelector(`#concept-${design.key}.is-active`);
  const size = await mobile.evaluate(() => ({ innerWidth: window.innerWidth, docScrollWidth: document.documentElement.scrollWidth, bodyScrollWidth: document.body.scrollWidth }));
  const appMetrics = await mobile.locator(`#concept-${design.key} .app article[data-screen="home"]`).evaluate((el) => ({ scrollHeight: el.scrollHeight, clientHeight: el.clientHeight, scrollWidth: el.scrollWidth, clientWidth: el.clientWidth }));
  const pass = size.docScrollWidth <= size.innerWidth + 1 && size.bodyScrollWidth <= size.innerWidth + 1 && appMetrics.scrollWidth <= appMetrics.clientWidth + 1 && appMetrics.scrollHeight <= appMetrics.clientHeight + 1;
  report.mobile[`${design.key}/home`] = { pass, ...size, ...appMetrics, screenshot: `screens/mobile-${design.key}-home.png` };
  await mobile.screenshot({ path: path.join(screenshots, `mobile-${design.key}-home.png`) });
}
await mobileContext.close();

await context.close();
await browser.close();

const failedScreens = Object.entries(report.screens).filter(([, v]) => !v.pass).map(([k]) => k);
const failedInteractions = Object.entries(report.interactions).filter(([, v]) => !v.pass).map(([k]) => k);
const failedMobile = Object.entries(report.mobile).filter(([, v]) => !v.pass).map(([k]) => k);
report.summary = {
  screens: Object.keys(report.screens).length,
  passedScreens: Object.keys(report.screens).length - failedScreens.length,
  failedScreens,
  failedInteractions,
  failedMobile,
  browserErrorCount: browserErrors.length,
  ok: failedScreens.length === 0 && failedInteractions.length === 0 && failedMobile.length === 0 && browserErrors.length === 0,
};
await fs.writeFile(path.join(out, "report.json"), JSON.stringify(report, null, 2) + "\n", "utf8");
console.log(JSON.stringify(report.summary, null, 2));
if (!report.summary.ok) process.exitCode = 1;
