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

/* ---------- My Mix: one checkbox per design × screen ---------- */
await page.locator(".screen-button[data-screen='home']").click();
await page.locator("#mix-toggle").click();
const mixOpen = await page.locator("#mix-dialog").isVisible();
const mixRowsCount = await page.locator("#mix-rows .mix-row").count();
const mixInputsCount = await page.locator("#mix-rows input[data-mix-screen]").count();
const mixDefaultChecked = await page.locator("#mix-rows input:checked").count();
const mixDefaultHome = await page.locator("#mix-rows input[data-mix-screen='home']:checked").inputValue();
await page.screenshot({ path: path.join(screenshots, "mix-builder-default-1440.png") });
record("interactions", "mixBuilderCheckboxMatrix", mixOpen && mixRowsCount === 7 && mixInputsCount === 63 && mixDefaultChecked === 7 && mixDefaultHome === "d", { mixOpen, mixRowsCount, mixInputsCount, mixDefaultChecked, mixDefaultHome });

/* Customize: Home from Neon instead of default Bloom */
await page.locator(".mix-choice:has(input[data-mix-screen='home'][value='b']) .mix-choice-ui").click();
const mixHomeAfter = await page.locator("#mix-rows input[data-mix-screen='home']:checked").inputValue();
const mixHomeCheckedCount = await page.locator("#mix-rows input[data-mix-screen='home']:checked").count();
const mixApplyLabel = await page.locator("#mix-apply").textContent();
await page.locator("#mix-apply").click();
await page.waitForFunction(() => document.querySelector(".review-stage")?.classList.contains("is-mix"));
const mixBannerText = await page.locator("#mix-banner-title").textContent();
const mixVisiblePanes = await page.locator(".concept-pane:visible").count();
const mixFirstPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixFirstScreen = await page.locator(".concept-pane:visible .app").getAttribute("data-active-screen");
await page.screenshot({ path: path.join(screenshots, "mix-custom-home-1440.png") });
record("interactions", "mixCustomizeHome", mixHomeAfter === "b" && mixHomeCheckedCount === 1 && mixApplyLabel === "Open my mix" && mixBannerText === "Home from Neon Pulse" && mixVisiblePanes === 1 && mixFirstPane === "concept-b" && mixFirstScreen === "home", { mixHomeAfter, mixHomeCheckedCount, mixApplyLabel, mixBannerText, mixVisiblePanes, mixFirstPane, mixFirstScreen });

/* Navigate the hybrid: Checks comes from Fluent, then History from Brick via Fluent's own rail */
await page.locator(".screen-button[data-screen='checks']").click();
const mixChecksPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixChecksBanner = await page.locator("#mix-banner-title").textContent();
await page.locator("#concept-f [data-nav][data-go='history']").click();
const mixHistoryPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixHistoryBanner = await page.locator("#mix-banner-title").textContent();
await page.screenshot({ path: path.join(screenshots, "mix-hybrid-history-from-brick-1440.png") });
record("interactions", "mixHybridNavigation", mixChecksPane === "concept-f" && mixChecksBanner === "Checks from Fluent Mica" && mixHistoryPane === "concept-h" && mixHistoryBanner === "History from Brick Pop", { mixChecksPane, mixChecksBanner, mixHistoryPane, mixHistoryBanner });

/* Edit existing mix with preset, then exit */
await page.locator("#mix-edit").click();
const mixReopenChecked = await page.locator("#mix-rows input:checked").count();
const mixUpdateLabel = await page.locator("#mix-apply").textContent();
const mixExitVisible = await page.locator("#mix-exit").isVisible();
await page.locator("[data-mix-preset='aurora']").click();
const mixAuroraChecked = await page.locator("#mix-rows input:checked").count();
const mixAuroraValues = await page.locator("#mix-rows input:checked").evaluateAll((els) => [...new Set(els.map((el) => el.value))]);
await page.locator("#mix-apply").click();
await page.waitForFunction(() => !document.querySelector("#mix-dialog") || document.querySelector("#mix-dialog").hidden);
const mixAuroraPane = await page.locator(".concept-pane:visible").getAttribute("id");
const mixAuroraBanner = await page.locator("#mix-banner-title").textContent();
await page.locator("#mix-toggle").click();
await page.locator("#mix-exit").click();
const mixExited = await page.locator(".review-stage").evaluate((el) => !el.classList.contains("is-mix"));
const mixBannerHidden = await page.locator("#mix-banner").isHidden();
record("interactions", "mixPresetEditAndExit", mixReopenChecked === 7 && mixUpdateLabel === "Update my mix" && mixExitVisible && mixAuroraChecked === 7 && mixAuroraValues.join(",") === "a" && mixAuroraPane === "concept-a" && mixAuroraBanner === "History from Aurora Command" && mixExited && mixBannerHidden, { mixReopenChecked, mixUpdateLabel, mixExitVisible, mixAuroraChecked, mixAuroraValues, mixAuroraPane, mixAuroraBanner, mixExited, mixBannerHidden });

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
