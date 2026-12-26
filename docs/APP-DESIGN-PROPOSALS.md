# RootMyPoco app design proposals

> **Current proposal:** nine genuinely different app directions, built as an
> interactive HTML review. Directions D–I were added in the nine-direction expansion below. The earlier 24-page PDF and raster PNGs were superseded
> because all three concepts reused one composition with different colours. They
> remain in the repository only as a historical record.

These are **interactive design prototypes with simulated values**, not implemented
features or actual device results. No Android app code was changed for these
proposals. The installed signed app remains the dark `v0.2.0-alpha.4` controller.

## Open the interactive HTML review

**[Launch the RootMyPoco three-direction design review](designs/html/index.html)**

**Hosted website:** <https://skyzea1.github.io/poco-f4-nobl-root/> — deployed by
GitHub Actions from the built self-contained page.

The deliverable is a single self-contained HTML file. It needs no server, build,
package install, or network connection; the CSS, markup, and JavaScript are inline.

### How to compare

- **A / B / C tabs** at the top switch between Aurora Command, Neon Pulse, and
  Obsidian Calm. The expansion adds **D–I** tabs for M3 Bloom, Liquid Glass,
  Fluent Mica, Glyph Matrix, Brick Pop, and Soft Clay. Arrow keys, Home, and End
  work on the nine-tab list.
- **Preview screen rail** selects any of the seven screens. Previous/next buttons
  step through them in order.
- **Compare designs** opens a chooser with a checkbox for each of A–I. Nothing is
  selected automatically; tick any two or more directions and choose
  **Compare N selected**. Presets include Original three, New six, All nine and
  Clear. While comparing, reopen the chooser to edit the selection or Exit compare.
  Selected tabs show a check mark, and changing the preview screen keeps the chosen
  subset in sync. Shareable links encode the subset, e.g.
  `#compare/a,d,i/integrity`.
- **My Mix** is an autosaving guided studio. It opens at **Mix 1 of 7 · Home** with nine large design checkboxes for that screen. Checking a design saves immediately to local storage and the URL hash, updates the live preview beside the builder, and shows a saved confirmation. **Save & next** moves through Live Root, Checks, Integrity, History, Settings and Recovery in order; **Back** and the seven-step progress rail allow revisiting any saved screen. The last step finishes to the complete hybrid preview. Presets include Example mix, All Aurora, Surprise me and Clear. Mixes persist across reloads and share via #mix/d,e,f,g,h,i,c/home.
- Each prototype has its **own working in-app navigation**: Aurora's vertical
  command rail, Neon's floating bottom dock, and Calm's chapter-list overlay.
- Shareable hashes include `#a/home`, `#b/live`, `#c/recovery`, and
  `#compare/checks`.

### Direction summary — different beyond colour

| Direction | Layout and navigation | Typography | Spacing and shape |
|---|---|---|---|
| **A · Aurora Command** | Persistent 48px vertical command rail; instrument modules; dense data tables; terminal-first logs; session tail on overview. | Cascadia/Consolas monospace for nearly all UI and data; Bahnschrift condensed uppercase titles. | Dense 8–14px rhythm, 1px outlines, square 2–4px corners, rectangular commands and block toggles. |
| **B · Neon Pulse** | Centred conic-gradient radial gauge; floating capsule dock; rounded bento scanner bays; oversized live-stage hero; luminous archive bands. | Oversized Bahnschrift 800 caps up to 96px; Segoe UI for supporting copy; mono only inside telemetry feeds. | Dramatic gaps up to 28px, 21–44px radii, thick coloured borders, glows, pill buttons and switches. |
| **C · Obsidian Calm** | Editorial masthead and chapter-menu overlay; serif headlines; hairline lists; two-column diagnostic spread; sage-paper field notebook instead of a terminal. | Georgia regular and italic from 21–57px; Segoe UI humanist sans for reading; monospace only for technical values. | Generous 28px margins, airy pauses, warm-grey hairlines, soft 14–19px corners, almost no shadow. |

**Light-first note for C:** Obsidian Calm is intentionally a daylight ivory editorial
direction to explore a different mood and hierarchy. The shipped app remains dark
by default. If C is selected, choose either its deliberate light-first identity or
ask for the same layout translated into a warm dark theme.

### Design A — Aurora Command

- A pocket operations console for people who want telemetry up front.
- **Overview:** active-session stamp, capability metrics, five-segment chain, device
  telemetry, rectangular actions, and a durable session-tail terminal.
- **Live root:** compact telemetry strip, four-stage phase track, log-dominated
  terminal with line timestamps, and an amber safety notice.
- **Checks:** classification block plus two ruled tables: temporary session
  evidence and persistent artifact scan.
- **Integrity:** two dense diagnostic modules with a grid of facts and an explicit
  server-required Play Integrity state.
- **History:** filter chips, three ledger rows, expanded terminal trace, copy/clear
  command buttons.
- **Settings:** numbered configuration modules, segmented theme control, hard
  interlock toggles and build matrix.
- **Recovery:** red incident alert, fault explanation, post-reboot snapshot matrix,
  numbered commands and retry controls.

### Design B — Neon Pulse

- A kinetic cockpit that turns kernel telemetry into a bold, energetic instrument.
- **Overview:** large circular ROOT ACTIVE gauge with orbiting status chips, neon
  call-to-action, four glowing scanner tiles and a five-item floating dock.
- **Live root:** outlined 96px stage numeral, oversized CREDENTIAL WRITE headline,
  gradient progress pills, dark luminous live feed and rounded warning banner.
- **Checks:** circular 7/7 score orb, hero classification card, six compact evidence
  chips, magenta artifact bay and gradient re-scan pill.
- **Integrity:** cyan TEE VERIFIED proof card with fact capsules, followed by an
  amber NOT CONFIGURED server card with verdict pills and prerequisite inset.
- **History:** featured gradient run card, two compact status bands, dark stream
  card and pill actions.
- **Settings:** appearance pills, rounded safety/control cards with gradient
  switches, compact integrity controls and build grid.
- **Recovery:** poster-scale gradient warning, reassuring phone-safe card with
  status chips, colour-coded reboot playbook and two large pill actions.

### Design C — Obsidian Calm

- An unhurried, magazine-like reading experience for the same sensitive operations.
- **Overview:** oversized serif "Session verified." statement, three editorial
  stats, hairline device list, forest pill action and underlined text links.
- **Live root:** large serif "Credential write." with italic terracotta timer,
  minimal dotted progress line, sage "Field notes, live" ledger and calm margin
  warning.
- **Checks:** serif headline and lead, then a two-column editorial spread: session
  evidence in memory beside persistent artifacts on disk.
- **Integrity:** "Proof, not promises." with serif hardware statement, two-column
  facts, warm "Not configured." status, verdict list and terracotta prerequisites.
- **History:** journal entries with italic numerals, serif outcomes, a selected
  verified run, sage trace ledger and typographic copy/clear links.
- **Settings:** understated preference rows with olive switches, editorial colophon
  grid and license link.
- **Recovery:** gentle "Not verified. Still safe." headline, sage reassurance block,
  hairline facts, roman-numeral next steps and a forest retry pill.

## Trusted design tool: Penpot

We reviewed current web and GitHub evidence before continuing the redesign and
selected **[Penpot](https://penpot.app/)** as the guiding app design tool.

### Why Penpot

- **Trusted and open source:** MPL-2.0, hosted and self-hostable, with a public
  development repository at [penpot/penpot](https://github.com/penpot/penpot).
- **Actively maintained:** checked through GitHub on **2026-12-25**; the repository
  showed **63,749 stars**, **4,595 forks**, **285 watchers**, and was pushed the same
  day. Latest release observed: **[2.20.0](https://github.com/penpot/penpot/releases/tag/2.20.0)**
  published **2026-12-09**. The official docs also live in the repository.
- **Clear documentation:** dedicated guides for design tokens, design systems,
  flexible layouts, prototyping, plugins and self-hosting.
- **Real design-tool scope:** unlike a component library alone, Penpot covers
  tokens, reusable components, Flex/Grid layout, prototyping, inspect and handoff.

### How Penpot guided this redesign

1. **Flexible layouts map to production CSS.** Penpot's
   [Flexible Layouts guide](https://help.penpot.app/user-guide/designing/flexible-layouts/)
   says Flex Layout is built on CSS Flexbox and Grid Layout on CSS Grid, and that
   Inspect produces usable code. These prototypes therefore use real CSS Grid and
   Flexbox for every distinctive composition rather than drawing three skins over
   one static grid.
2. **Token levels separate meaning from local variants.** Penpot's
   [developer UI guide](https://help.penpot.app/technical-guide/developer/ui/)
   describes primary raw values, semantic theme tokens, and local component tokens.
   Each direction here is its own scoped theme using semantic CSS custom properties;
   component-specific variables such as `--tile-color`, `--sheet-accent`, and
   per-design radius/accent roles keep variants local.
3. **Design tokens are portable.** Penpot's
   [Design Tokens documentation](https://help.penpot.app/user-guide/design-systems/design-tokens/)
   describes W3C DTCG-style JSON import/export, with first-level keys treated as
   token-set names for a single JSON import. We prepared
   **[penpot-tokens.json](designs/html/penpot-tokens.json)** with three sets and
   **104 tokens** total:
   - Aurora Command: 31 tokens
   - Neon Pulse: 35 tokens
   - Obsidian Calm: 38 tokens

   The file covers colour roles, spacing dimensions, radii, font families, type
   sizes, and weights. JSON syntax and token counts were validated. It is prepared
   for import via Penpot's Tokens panel; it has **not** been exercised inside a
   hosted Penpot file in this session.
4. **Prototype through linked screens.** Penpot's
   [Prototyping guide](https://help.penpot.app/user-guide/prototyping-testing/prototyping/)
   connects boards as interactive screens. The HTML review follows that principle
   with linked seven-screen navigation inside each direction plus outer comparison
   tabs and synchronized side-by-side mode.

The guiding principle taken from Penpot is **systematic differences, not decoration**:
each concept has its own information rhythm, type voice, spacing rules, controls and
navigation, while preserving the same product truth and seven-screen coverage.

## Shared product truthfulness

- All data, timestamps, durations, check results and history entries are simulated
  design states. The home screens show an illustrative verified active session and
  therefore offer reboot-to-clean-up rather than starting another run. The live
  root screen is a separate illustrative in-progress state.
- The root checker separates **temporary in-memory evidence** (uid/euid, repaired
  gid, capabilities, SELinux while active, cleanup markers) from a **persistent
  artifact scan** (`su`, root-manager traces, mounts, AVB, verity). A clean disk
  scan does not mean the memory-only root session is inactive.
- Play Integrity is **NOT CONFIGURED / NOT CHECKED** in every direction until a real
  trusted server returns decoded verdicts. Hardware TEE attestation is not a Play
  Integrity verdict. No Google credentials belong in the APK.
- Secondary mock controls such as copy/export/theme pills are visual examples; the
  prototype's tabs, screen rail, in-app navigation, chapter menu and compare mode
  are working interactions.

## Remote verification — no PC rendering

All browser rendering and interaction tests for the final HTML run on a disposable
**GitHub Actions Ubuntu runner** using Playwright. The workflow is
[`.github/workflows/design-qa.yml`](../.github/workflows/design-qa.yml), with the
test script at [verify.mjs](designs/html/qa/verify.mjs). It uploads remote screenshots
and `report.json` as the `rootmypoco-html-design-qa` artifact.

Final run: **GitHub Actions 51727779061 — success**.

- **21 / 21** desktop screens passed navigation, active-screen, vertical-fit,
  horizontal-fit and element-overflow checks at 1440×1120.
- **All interaction checks passed:** keyboard tabs, screen stepper, Aurora rail,
  Neon dock and recovery band, Calm chapter menu/open/close/Escape, recovery from
  journal, compare all three, exit compare, and deep link to compare/integrity.
- **All three mobile smoke checks passed** at 390×900 with no document or screen
  overflow.
- **Zero browser console or page errors.**
- Final refreshed remote screenshots were reviewed for Aurora home/live/history,
  Neon home/live, and Calm integrity/settings after fixing two vertical-fit issues,
  the Neon header overlap, and a clipped scanner label.

The earlier [24-page raster PDF](designs/RootMyPoco-Full-App-Design-Proposals.pdf)
and individual PNGs under `designs/full/` are retained only as superseded history.

## Decision requested

Choose **A**, **B**, **C**, or a deliberate combination (for example, “C editorial
typography with A's terminal density”). After approval, the implementation order is:

1. live log polling and phase timeline;
2. offline root/tamper checker;
3. offline Key Attestation summary;
4. optional server-assisted Play Integrity panel with honest Not configured state;
5. selected visual redesign in the Android Compose app;
6. remote signed prerelease and phone validation.

## Nine-direction expansion — six new systems

Added after user request to keep researching and adding genuinely different
directions. Each has seven working screens, a unique layout grammar, type voice,
spacing system and navigation; none is a recolour of another.

| Direction | Reference researched | Distinct design expression |
|---|---|---|
| **D · M3 Bloom** | [Material 3 Expressive](https://m3.material.io/) and [Material 3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3) | Tonal pastel hero blobs, large friendly sans display, rounded bento tiles, filled/tonal pills and a five-destination Material navigation bar. |
| **E · Liquid Glass** | [Apple HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials) and [Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass) | Rich twilight depth behind specular translucent control layers; floating circular controls, grouped inset lists and a detached glass capsule tab bar. |
| **F · Fluent Mica** | [Fluent 2 Material](https://fluent2.microsoft.design/material) and [Fluent 2 Shapes](https://fluent2.microsoft.design/shapes) | Tinted dark Mica-like chrome, Segoe UI Variable, compact left NavigationView rail, command/search bar, subtle elevation, InfoBars and Fluent switches. |
| **G · Glyph Matrix** | Nothing OS monochrome/glyph industrial language and Teenage Engineering-style hardware controls (web references were inconsistent; treated as inspiration only) | Pure black, phosphor white and signal red; OCR/Courier dot-matrix type, seven mechanical top keys, segmented LED strips, stark inverted panels and square controls. |
| **H · Brick Pop** | [NN/g Neobrutalism](https://www.nngroup.com/articles/neobrutalism/) and [neubrutalism.com guide](https://neubrutalism.com/) | Canary-yellow base, thick ink outlines, hard offset shadows, Arial Black/Impact display, colour-blocked sticker cards and chunky buttons. |
| **I · Soft Clay** | [Claymorphism design guide](https://www.setproduct.com/blog/claymorphism-design-guide) | Pastel lavender/peach/mint clay, oversized rounded type, tinted outer shadows plus bright/dark inset edges, puffy buttons and a squishy floating tray. |

### Remote-only assembly and QA

The user requested no further local PC compute. Modular source files now live in
`docs/designs/html/src/`; [build.py](designs/html/build.py) and
[verify.mjs](designs/html/qa/verify.mjs) run on the GitHub Actions Ubuntu runner.
The workflow assembles `index.html`, renders every screen, checks fit and
interactions, uploads screenshots/report, then commits the built self-contained
page back to `main` only when QA succeeds.

### Bottom navigation pass

Navigation controls for **A Aurora Command, C Obsidian Calm, F Fluent Mica, G Glyph Matrix and H Brick Pop** now sit at the bottom of every screen, restyled in each direction's own visual language. B Neon Pulse, D M3 Bloom, E Liquid Glass and I Soft Clay already used bottom navigation. Remote QA run 51741842207 passed all 63 screens and geometry checks for the five moved bars.


## Final Edition — user-selected standardized mix

The user approved this custom mix:

| Screen | Source direction | Standardized expression |
|---|---|---|
| Home | I · Soft Clay | Pastel clay material with unified typography, one-line hero headline, single-line status tiles and clearer copy. |
| Live Root | E · Liquid Glass | Aurora-depth glass with shared title scale, cleaner feed spacing and consistent dock geometry. |
| Checks | D · M3 Bloom | Tonal Material cards, shared type scale and floating rounded bottom navigation. |
| Integrity | D · M3 Bloom | Tonal hardware proof and honest Play Integrity state with improved readability. |
| History | I · Soft Clay | Puffy archive cards with larger trace type, clearer hierarchy and consistent controls. |
| Settings | D · M3 Bloom | Readable labels, single-line NOT CONFIGURED badge, balanced padding and unified metadata. |
| Recovery | E · Liquid Glass | Calm glass recovery report with unified type scale, spacing and navigation. |

Direct hosted link: <https://skyzea1.github.io/poco-f4-nobl-root/#mix/i,e,d,d,i,d,e/recovery>

Opening that exact mix hash automatically activates **Final Edition** styling while keeping each chosen screen's material identity. The header also exposes an “Open Final Edition” shortcut. Standardization includes one font family for UI copy, shared title/subtitle/body scale, one bottom-navigation footprint, one icon set, aligned margins and status spacing, plus copy/wrapping fixes identified in the remote previews.

Standardized previews are hosted at /previews/final-home-app.png, /previews/final-live-app.png, /previews/final-checks-app.png, /previews/final-integrity-app.png, /previews/final-history-app.png, /previews/final-settings-app.png, and /previews/final-recovery-app.png. Final remote verification: **GitHub Actions run 51888911841 — success**, 63/63 lab screens, all interactions including all seven Final Edition fit checks, mobile smoke checks and zero browser errors.

## Final Themes — six appearance-only skins on the frozen Final Edition

**Final Themes is not a new layout.** It is the approved Final Edition with only its paint changed. The earlier attempt that reused the raw D/E/I prototypes as separate layouts was wrong and has been removed. The original prototypes remain available as lab directions, but they are not what Final Themes renders.

Every mode renders the **same seven Final Edition screens**, using the same DOM nodes, wording, typography, spacing, component sizes, positions and bottom navigation as the approved mix. Only colours, gradients, surfaces, borders, shadows, translucency and depth change. There are no typography, spacing, geometry or copy overrides in the theme layer.

| Screen | Frozen Final Edition pane used by every theme | Layout source preserved |
|---|---|---|
| Home | concept-i, Home | Soft Clay-origin hero, button, four tiles, footnote and dock geometry from Final Edition. |
| Live Root | concept-e, Live | Liquid Glass-origin header, stage card, progress bars, feed, safety card and dock geometry from Final Edition. |
| Checks | concept-d, Checks | M3 Bloom-origin score card, two evidence cards, rows, note, button and navigation geometry from Final Edition. |
| Integrity | concept-d, Integrity | M3 Bloom-origin hardware-proof card, facts, Play card, verdict rows, backend button and note geometry from Final Edition. |
| History | concept-i, History | Soft Clay-origin featured run, two run rows, trace well, action buttons and dock geometry from Final Edition. |
| Settings | concept-d, Settings | M3 Bloom-origin appearance, safety, integrity and build cards, toggles, segmented control and note geometry from Final Edition. |
| Recovery | concept-e, Recovery | Liquid Glass-origin alert card, safe-state card, safeguards, numbered steps, action buttons and dock geometry from Final Edition. |

### Three materials × two appearances

| Direction | Dark | Light |
|---|---|---|
| **Liquid Glass** | Deep aurora blues, violet and pink with translucent frosted cards, bright white type, glass highlights and capsule dock. | Daylight cyan, lilac and peach aurora with milky frosted cards, navy ink, teal positives, amber warnings and blue primary action. |
| **M3 Bloom** | Plum-charcoal tonal canvas with deep lavender, mint, sky, rose and peach containers, bright tonal values and rounded Material navigation. | Expressive pastel light with lavender/pink hero surfaces, explicit mint/sky/lavender/peach tiles, tonal cards and Material navigation. |
| **Soft Clay** | Midnight navy clay with indigo, teal, rose and sky puffed tiles, tinted dark shadows, luminous inset edges and pastel accent type. | Original pastel clay: lavender, mint, peach and sky puffy surfaces, soft extruded controls and rounded clay dock. |

Direct links: [Liquid Glass Dark](https://skyzea1.github.io/poco-f4-nobl-root/#theme/e/dark/home) · [Liquid Glass Light](https://skyzea1.github.io/poco-f4-nobl-root/#theme/e/light/home) · [M3 Bloom Dark](https://skyzea1.github.io/poco-f4-nobl-root/#theme/d/dark/home) · [M3 Bloom Light](https://skyzea1.github.io/poco-f4-nobl-root/#theme/d/light/home) · [Soft Clay Dark](https://skyzea1.github.io/poco-f4-nobl-root/#theme/i/dark/home) · [Soft Clay Light](https://skyzea1.github.io/poco-f4-nobl-root/#theme/i/light/home).

### What the theme layer may and may not touch

- **Allowed:** color, ackground, ackground-color, ackground-image, order-color, ox-shadow, 	ext-shadow, ackdrop-filter and custom-property palette values. Every theme stylesheet is audited against this list.
- **Forbidden in theme CSS:** padding, margins, widths, heights, positions, display, grid/flex geometry, gap, border widths, border radii, font family/size/weight, line height, letter spacing, text transform and transforms.
- **Content is frozen too:** no label, sentence, status, value or button wording changes. Existing chip labels in the approved DOM remain as written.
- **Mode routing:** choosing a direction or appearance changes only body paint classes and toolbar state. The visible pane for each screen always comes from FINAL_MIX. Settings always uses the Final Edition D pane; its selected DARK/LIGHT segment mirrors the toolbar appearance.

### Restored baseline and cloud verification

The approved d.css, d.html, .css, .html, i.css, i.html and inal.css were restored byte-for-byte to commit bfc4f8. Theme-mode fit overrides were removed. New paint-only files provide the missing cross-theme skins: Liquid Glass on the final I/D screens, M3 Bloom on the final I/E screens, and Soft Clay on the final D/E screens.

GitHub Actions run **51902923605 — success** built and deployed the correction. It passed **63/63** original lab screens, all existing interactions, mobile smoke checks and zero browser errors. The new frozen-layout checks first capture the approved Final Edition baseline for every screen, including each rendered article and dock node. Each of the six theme modes is then compared on every screen for:

- element count and text content;
- x/y position, width and height within 0.06px;
- computed font family, size, weight, style, line height, letter spacing and text transform;
- display, position, flex/grid geometry, gap, padding, margins, border widths and radii, box sizing and transforms.

Result: **zero geometry, typography or content differences across all 42 theme renders**. Direction and appearance paint signatures are all distinct, toolbar switching keeps the same Home pane, and every mode passes overflow checks. Appearance-state classes such as .on on the Dark/Light labels are deliberately excluded from geometry identity because that selection is expected to move.

Implementation commits: 8925fa4 (frozen layout and paint-only skins), 217004e (geometry comparison excludes appearance-state class). Previews are refreshed at /themes/theme-{e|d|i}-{dark|light}-{home|live|checks|integrity|history|settings|recovery}.png. These remain HTML proposals; Android app code is still untouched.
