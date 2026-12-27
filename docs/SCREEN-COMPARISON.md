# RootMyPoco screen comparison — current alpha10 vs new applied proposal

> **Current architecture note (`v0.4.0-alpha.3`):** The 7-screen alpha10/alpha11 M3 Bloom comparison below is retained as design history; current `main` uses the consolidated 4-destination Material 3 & M3 Expressive layout in [`M3-EXPRESSIVE-REDESIGN.md`](M3-EXPRESSIVE-REDESIGN.md).


**Hosted side-by-side gallery:** [skyzea1.github.io/poco-f4-nobl-root/compare/](https://skyzea1.github.io/poco-f4-nobl-root/compare/)  
**Full interactive new mockup:** [skyzea1.github.io/poco-f4-nobl-root/checkers/](https://skyzea1.github.io/poco-f4-nobl-root/checkers/)  
**Source:** [`docs/designs/compare/`](designs/compare/) · [baseline HTML](designs/compare/current.html) · [comparison gallery](designs/compare/index.html)

> **Implementation status (updated 27 Dec 2026):** the current-build features in the “New” column were implemented in Compose as `v0.3.0-alpha.11`, passed 20 JVM tests and were built/signed in the cloud. Signed alpha11 and alpha12 were then installed on the POCO F4. On-device testing found Integrity's missing TEE backend label/truncated values and the missing verified Recovery route; **alpha12** (versionCode 13, `deedfb0`, 20 tests, signed run `52023998931`) fixes them. Alpha12 Integrity, Checks, Settings and History were observed on-device. The verified-only Home/Live/Recovery and featured History proof-chip states still need a successful native run to observe live. The illustrative future Play Integrity backend preview remains HTML-only and is not in the APK.

## Method

- **Current column:** faithful HTML baseline reconstructed from the installed alpha10 M3 Bloom Compose sources (`M3BloomTheme.kt`, `M3BloomComponents.kt`, `M3BloomScreens.kt`, `M3BloomSecondaryScreens.kt`, `OfflineChecks.kt`). The phone was not connected for capture, so this is explicitly a source-rendered baseline, **not a device screenshot**.
- **New column:** the applied HTML proposal from the interactive gallery, rendered at the same 430 CSS-px device width.
- **Same sample state on both sides:** dark M3 Bloom theme, one verified temporary-root session, local TEE attestation verified, seven offline checks with six clear + one informational, three archived runs, Play Integrity not configured.
- **Full scroll length:** each PNG includes the complete screen content, so added cards/rows explain height changes rather than viewport cropping.
- **Navigation unchanged:** the five bottom destinations remain Home, Live, Checks, History, Settings. Integrity and Recovery remain secondary screens without a dock entry.

## At a glance

| # | Screen | Current height | New height | Primary change |
|---|---|---:|---:|---|
| 01 | Home | 812 px | 1142 px | Scoped hero badges + returned root-session evidence card |
| 02 | Live | 1285 px | 1546 px | “How to read this run” card + OUR PATH flag + Copy |
| 03 | Checks | 1219 px | 1512 px | Seven collapsed tonal cards become evidence accordions |
| 04 | Integrity | 1137 px | 1398 px | Raw local TEE record, fourth Play row, future-result preview |
| 05 | History | 1138 px | 1267 px | Proof chips, own-root scope note, selectable earlier traces |
| 06 | Settings | 1469 px | 1485 px | Consistent evidence counts: OFFLINE → 6/7 CLEAR |
| 07 | Recovery | 847 px | 1143 px | Direct-evidence card between verdict and safety reassurance |

## 01 · Home

- **Changed:** hero adds `VERIFIED THIS RUN`, `MEMORY ONLY`, `uid 0 · full caps`; current verified state hides the sky actions card, while new shows **Root-session actions · returned** with kernel identity, SELinux context and capability sets.
- **Unchanged:** header, gradient hero title/subtitle, primary Reboot action, four tonal tiles/values, version row, dock.

## 02 · Live

- **Changed:** new sky **How to read this run** card separates direct proof, expected own-root steps and scope; Stage 1 gets an **OUR PATH** flag; terminal gains a working Copy button.
- **Unchanged:** verified hero/status/elapsed timer, six phase bars, six timeline step names/details, dark terminal content, Reboot action, dock.

## 03 · Checks

- **Changed:** each of seven rows becomes an accordion with **Observed · How · Scope & limit · Raw**; temporary-session evidence is expanded by default; tags such as `OUR ROOT`, `THIS RUN ONLY`, `EXPECTED` and `FINITE SEARCH` appear; summary label `CHECKS` → `CLEAR`, wording `0 need review` → `0 flagged`.
- **Unchanged:** mint summary card, 6/7 clear count, seven exact tonal colours/titles, pill “Temporary session ≠ persistent root”, offline footnote, refresh action, dock.

## 04 · Integrity

- **Changed:** mint hardware card gains an inspectable dark **Raw attestation record** marked local/illustrative; peach Play card adds fourth **App & account** row; a gallery-only switch previews a clearly labelled illustrative future backend result with ✓/× tri-state rows, SPIC-style grouped Device/App/Account/Request details and raw-response dialog.
- **Unchanged:** secondary-screen back navigation, “Honest proof.”, eight-cell hardware facts grid, local TEE vs Play separation, current `SERVER REQUIRED · NOT CONFIGURED`, existing three rows, prerequisites, footnote, refresh action. **No sixth dock item.**
- **Extra future preview:** the future-backend state is not the current build. It exists only behind the gallery switch and is labelled `ILLUSTRATIVE FUTURE STATE · NOT CURRENT BUILD`.

## 05 · History

- **Changed:** featured verified run gets six proof chips (`uid 0`, `clean gid`, `full caps`, `ROOT_APP_OK`, `AUTO_RC=0`, `NATIVE_RC=0`) and an “Ours — this run only” scope note; earlier failed/verified runs can be selected in the interactive HTML and update the trace title, status and excerpt.
- **Unchanged:** observed-reliability card and disclaimer, featured lavender card, earlier-run rows, dark trace, Copy/Clear actions, dock.

## 06 · Settings

- **Changed:** pink Integrity card offline row adds `1 informational` and its pill changes `OFFLINE` → `6/7 CLEAR`; appearance and live-polling controls remain interactive in the new HTML.
- **Unchanged:** all four cards and order, locked safety rows, hardware `VERIFIED`, Play `NOT CONFIGURED`, six payload/build cells, updates button, legal footnote, dock.

## 07 · Recovery

- **Changed:** new lavender **Direct evidence · this run only** card lists root-child proof, marker/return-code agreement, memory-only cleanup and expected own-root SELinux path.
- **Unchanged:** secondary back navigation, “Verified, safely.”, mint verified hero and scope pills, “The phone is safe” paragraph/cells, five numbered steps, View trace/Reboot actions, no dock.

## QA

[`qa/verify.mjs`](designs/compare/qa/verify.mjs) verifies all seven comparison pairs, natural pixel dimensions, changed/same notes, at-a-glance rows, Integrity future callout and the current baseline HTML (seven devices, five docks) with zero browser errors. **Latest cloud run:** [52015530655](https://github.com/skyzea1/poco-f4-nobl-root/actions/runs/52015530655).

*This comparison captures the source-rendered alpha10 baseline against the applied HTML proposal. After approval, the current-build features were implemented in Compose as alpha11 (20 JVM tests, signed cloud prerelease); on-device testing led to alpha12 display/route fixes and signed prerelease `app-v0.3.0-alpha.12`. The illustrative future Play Integrity state remains HTML-only. No native payload changed; the alpha11 native trials are recorded in the changelog and controller notes and did not leave verified root.*
