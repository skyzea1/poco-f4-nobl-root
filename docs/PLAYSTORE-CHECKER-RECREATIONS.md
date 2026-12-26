# Play Store photo retrieval → interactive HTML recreations

**Published gallery:** [skyzea1.github.io/poco-f4-nobl-root/playstore/](https://skyzea1.github.io/poco-f4-nobl-root/playstore/)

This study corrects the earlier invented standalone concepts. The user supplied three Google Play listings and asked for **all their photos** and HTML built from them for **all tabs**. Every unique published screenshot was downloaded at original resolution, inspected visually, and rebuilt as an original interactive HTML/CSS/JS recreation.

## 1. Sources and photo counts

Retrieved **27 December 2026** from the public US/English Play listings.

| App | Package | Developer | Listing | Carousel slots | Unique photos | Original sizes |
|---|---|---|---|---:|---:|---|
| SPIC — Play Integrity Checker | `com.henrikherzig.playintegritychecker` | Henrik Herzig | [Play Store](https://play.google.com/store/apps/details?id=com.henrikherzig.playintegritychecker) | 12 | **4** | 1080 × 2280 PNG |
| Play Integrity API Checker | `gr.nikolasspyr.integritycheck` | Nikolas Spiridakis | [Play Store](https://play.google.com/store/apps/details?id=gr.nikolasspyr.integritycheck) | 4 | **4** | 1440 × 3120 PNG |
| Advanced Root Checker: Magisk | `com.anu.developers3k.rootchecker` | 3k Developers | [Play Store](https://play.google.com/store/apps/details?id=com.anu.developers3k.rootchecker) | 21 | **14** | 1290 × 2796 PNG |

**Total: 37 carousel slots → 22 unique screenshots.** The other 15 slots are duplicates: SPIC repeats the same four screenshots three times; Advanced Root Checker repeats its tablet images in slots 15–21. The HTML gallery displays all 22 unique photos; [`manifest.json`](designs/playstore/references/manifest.json) records each original Google image URL and local filename. Original-resolution PNGs were stored in the cloud review area; web copies under `references/` are resized to 540 px wide. App icons are included under `references/icons/`.

## 2. What the photos actually show

### SPIC — four tabs, four unique photos

1. **Play Integ.** — light theme. White cards on pale lavender, vivid purple app bar and bottom navigation. “Request Settings” with Nonce Creation `local | server` and Check Verdict `local | server | google` segmented controls. Outlined “Make Play Integrity Request”. “Play Integrity Result:” with Device Integrity / Device recognition verdict showing three red rings + `NO_INTEGRITY`, App Integrity / App recognition verdict `UNEVALUATED`, Account Details / App licensing verdict `UNEVALUATED`, Request Details with nonce, package and timestamp.
2. **SafetyNet** — photographed in dark theme with **Raw JSON result** dialog open over the dimmed page. The dialog shows `apkCertificateDigestSha256`, `apkDigestSha256`, `apkPackageName`, `basicIntegrity:false`, `ctsProfileMatch:false`, `evaluationType:"BASIC"`, `nonce`, `timestampMs`, with Copy/OK.
3. **Settings** — light. Device Info card (model, Android version, security patch, Play Services version), Theme `system | light | dark`, Server URL field.
4. **About** — light. About paragraph, API Info buttons, Source code buttons, License and privacy policy buttons. Bottom dock has four items: Play Integ., SafetyNet, Settings, About.

### Play Integrity API Checker — one screen, four photographed states

The current listing photos are all the same single dark screen with toolbar, `< >` raw icon, overflow menu, three verdict rows and outlined CHECK button. Row order in the photos is Device, Basic, Strong:

| Photo | MEETS_DEVICE_INTEGRITY | MEETS_BASIC_INTEGRITY | MEETS_STRONG_INTEGRITY |
|---|---|---|---|
| 01 | yellow ? | yellow ? | yellow ? |
| 02 | green ✓ | green ✓ | green ✓ |
| 03 | green ✓ | green ✓ | red × |
| 04 | green ✓ | red × | red × |

### Advanced Root Checker — five dock tabs, phone + tablet photos

Fourteen unique marketing captures mix dark “Mountain Meadow” (navy/black + mint), pastel light, dark “Bam Red” accent, tilted phones and tablets with a left navigation rail. Five dock destinations are visible: **Root Check**, **Build Info**, **Why Root?**, **Settings**, **About**.

- **Root Check:** dark ready state “Device diagnostics / A closer look at your device’s root status.” + “Ready to scan”, Run diagnostics; dark live scanning state with radar, LIVE SCAN, “Checking Root...”, TEST 4 OF 10 / BusyBox Binary on phone (tablet photo shows TEST 3 OF 10 / Test Keys), completed cards appearing; light and dark “Not rooted” result with Indicators detected: 0, Open security dashboard, Run diagnostics again and Detail Check cards.
- **Build Info:** dark “Under the hood” screen with device profile card (Pixel 9 Pro, Android 16, API 36), Google Tensor G4 (4 nm), CPU configuration, Build details rows. Photos 07/14 show the **Manufacturer** info dialog (“Google — A company which produce the mobile phone.” with Share/OK).
- **Why Root?:** fixed light “Understand root” surface with search field, explanatory note and accordion questions (What is Root?, Why i want to do it?, Root Advantages, Root Disadvantages, Will it void my Warranty?, Will Rooting brick my device?, Can i un-root my phone?, Are any phones unrootable?, What is Flashing?).
- **Settings:** dark with Night Mode toggle, Accent color Mountain Meadow or Bam Red, Scan History and Security Dashboard cards.
- **About:** the dock item is visible in every screenshot, but **no About-tab content screen is published in the listing**. Our About recreation is therefore explicitly marked inferred from listing icon, developer, version 3.1.0 (Nov 2026) and public links. It is not claimed to be photo-matched.

## 3. HTML recreations

All three are original, dependency-free HTML/CSS/JS pages that work offline with no external fonts, libraries, trackers or network/device calls. They are design recreations, not the vendors’ APKs and not affiliated with the developers.

### [SPIC HTML](designs/playstore/spic.html)

- Four working bottom tabs: Play Integ., SafetyNet, Settings, About.
- Default system theme resolves light; Settings Theme buttons recolour the app dark/light/system. SafetyNet screenshot state uses dark theme.
- Raw JSON buttons open the dark Material-style dialog; Copy and OK work. SafetyNet JSON mirrors the photographed sample; Play JSON is an illustrative shaped response.
- Make Request buttons show a short requesting state only; no network is called.

### [Play Integrity API Checker HTML](designs/playstore/pichecker.html)

- Exact single-screen dark composition at 430 × 932: status bar, toolbar title, `< >` and overflow, three verdict rows at the photographed positions, outlined CHECK button.
- `?state=unknown|pass|basicfail|deviceonly` selects each photographed state. Clicking CHECK cycles through them with a brief CHECKING… state.
- `< >` or overflow opens a raw-response dialog shaped from the current state; Copy/Close work. No Play Integrity request is made.

### [Advanced Root Checker HTML](designs/playstore/anu.html)

- Five working dock tabs: Root Check, Build Info, Why Root?, Settings, About.
- Root Check defaults to dark ready. Run diagnostics starts a real ten-step in-page animation through the check names to a Not rooted result with ten detail cards. `?tab=root&state=scanning&test=4&theme=dark` freezes the photographed phone scanning state. `?tab=root&state=result&theme=light` shows the photographed light result.
- Build Info recreates the dark “Under the hood” screen. Info icons open the photographed-style Manufacturer dialog and related field explanations; Share copies text, OK closes.
- Why Root? renders the photographed light reading surface with working search filtering and expandable answers.
- Settings Night Mode toggles dark/light; Accent color cycles Mountain Meadow ↔ Bam Red. Values are illustrative.
- About is the inferred fifth tab described above.
- The HTML is a **mobile** recreation. The original photos also show tablet layouts with a left rail; those marketing captures are included in the reference gallery but are not rebuilt as a separate tablet HTML layout.

## 4. QA and hosting

[`qa/verify.mjs`](designs/playstore/qa/verify.mjs) runs on the cloud GitHub Actions Chromium runner and passed **14 checks** locally before deployment:

- All four SPIC tabs, dark SafetyNet raw dialog, theme switching, fields and buttons.
- All four Play Integrity Checker verdict states, CHECK cycling and raw response dialog.
- Anu ready → live scanning → ten-test result animation; photographed scanning freeze; light result; Build Info dialog; Why Root search/accordions; Settings dark/light and both accents; inferred About.
- Hub lists **22 source photos** and **16 recreation previews**; manifest resolves all 22 local reference files.
- Zero JavaScript/console errors; no network or device access.

The workflow publishes the hub and pages under `/playstore/`, copies all reference photos and icons, and copies the 16 generated previews from `design-qa/playstore/` to `/playstore/previews/`.

**Latest successful cloud run:** [design QA and Pages deployment 52010417389](https://github.com/skyzea1/poco-f4-nobl-root/actions/runs/52010417389) — all 14 recreation checks passed; hosted hub, three app pages, manifest, all 16 previews and reference photos verified over HTTPS (24/24 sampled assets returned HTTP 200). The hub’s 41 images (22 photos + 16 previews + 3 icons) all loaded locally with zero browser errors.

**Scope:** independent third-party apps, reviewed from their public listing photos. No APK was downloaded, decompiled or modified; no phone was touched; no RootMyPoco Android code changed.
