# Frosted Browse Conformance Implementation Plan

> **For agentic workers:** Execute inline as explicitly requested; do not delegate or request another execution-mode decision. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Repair all reported r3 discrepancies against the already approved option A and ship a verified signed r4 update.

**Architecture:** Preserve native browse routing, sizes, focus zoom, data loading and preferences. Fix structured metadata at the actual Kotlin production provider, apply licensed static Roboto only inside browse, retain the existing header callbacks while arranging its existing children, and correct dock geometry and full-card compositing.

**Tech Stack:** Android Java/Kotlin, Leanback, API 17+, Robolectric 4.6, Gradle, fontTools build-time static font instancing, Android SDK signing/ADB.

---

## Authority, assumptions and limits

- Reuse `docs\superpowers\specs\2026-10-24-frosted-browse-design.md` and the original `home-frosted-a.html`; their earlier approval is supplied in the current request, despite the historical spec's stale awaiting-review text.
- Literal corrections: normal-width font; uploader normally and views/publication on selection; centred, spaced reference-outline rail icons and reference colours; YouTube logo/wordmark left, existing large clock and avatar right, no top search; visible selected frosting.
- Approved tile frost is 50%, wallpaper 30%; preserve 110% native zoom without another animator.
- “Push, without waiting for the lock” authorizes this batch's TV APK transfer/update, not Git push. Record the advisory-lock waiver honestly; preserve peers' locks/files and all unrelated branding.
- No new visual direction, runtime dependency, settings, subtitle heuristics or per-video network calls.

### Task 1: Capture evidence and trace production paths

**Files:** existing browse presenters/layout/backdrop; `MediaServiceCore\youtubeapi\src\main\java\com\liskovsoft\youtubeapi\common\models\impl\mediaitem\BaseMediaItem.kt`; ignored `build\local-release\r4-*`.

- [x] Inspect actual r3 screenshot visually and read original CSS/SVG.
- [x] Fingerprint unrelated modified resources before edits.
- [x] Trace Home through `YouTubeContentService.getHomeObserve`, `BrowseService2`, `BaseMediaGroup`, `WrapperMediaItem`, `BaseMediaItem`, `Video.from` and browse binding.
- [x] Trace inflation, actual info-area ownership and row-header typography; record confirmed causes with final evidence.

### Task 2: Correct provider metadata, copy and recycling

**Files:** `BaseMediaItem.kt`, `MediaItemImpl.kt`, browse presenter tests, directly related provider serialization if required.

- [x] Add regression using real deserialized production `ItemWrapper`/`WrapperMediaItem`, not an accessor-only proxy: assert `Video.from(item)` and `Video.from(video)` retain uploader and views/publication.
- [x] Expose `userName` rather than incorrectly using `subTitle` as author; implement `getBrowseMetadata()` from `viewCountText`, `publishedTime`, `upcomingEventText`.
- [x] Preserve reliable structured values across existing metadata sync/string round-trip; accept historical seven-field strings without guessing.
- [x] Verify missing fields/rebinding/deselection clear recycled author/stats and generic subtitle remains unchanged.

### Task 3: Correct browse-only rendering and header

**Files:** new browse font helper/static font assets and OFL; `BrowseVideoCardPresenter.java`, `BrowseImageCardView.java`, `BrowseNavigationLayout.java`, new scoped icon drawable; `NavigateTitleView.java` scoped browse mode.

- [x] Instance local licensed Roboto at width 100, regular/medium/semibold/bold as needed; inspect static sfnt tables/metrics and retain OFL.
- [x] Apply actual assets after browse inflation/binding, including section headings, without touching search/player.
- [x] Arrange existing title children in browse mode: reference red play glyph plus YouTube left; existing date/time and account right; hide top search and avoid resurrection during preference/visibility updates.
- [x] Preserve avatar click/long-click, locale/date/time preferences, optional language/PiP controls and rail search focus access.
- [x] Use original SVG paths/stroke width 1.7, reference selected `#f6f6f6`/`#111`, dock `#202126d9`, inset/padding/gaps scaled into existing native rail width. Equal collapsed horizontal padding centres icons; keep expanded labels/children and short-screen scroll/RTL.
- [x] Clear the actual Leanback info area as well as replacement text container; match approved tint/sheen and whole-card outline without changing opacity to conceal a compositing bug.

### Task 4: Meaningful regressions and release validation

**Files:** browse presenter/navigation/backdrop tests, new focused production/header regressions; ignored build logs.

- [x] Exercise `CustomListRowPresenter` and its real wrapper/focus selection, full card background/info ownership, header tree and callback preservation.
- [x] Assert compatible packaged font identity/tables/width metrics in addition to assigned view typefaces. Legacy Robolectric cannot prove native glyph rasterization, natural line breaks or shader pixels: report this and validate on TV when authorized context permits.
- [x] Run targeted tests first with established JAVA_HOME/ANDROID_HOME/GRADLE_USER_HOME and `-I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain`.
- [x] Run combined common compact sections, all browse regressions, `:smarttubetv:assembleStstableRelease` and `:smarttubetv:lintStstableRelease`; retain exact test counts and reports.
- [x] Check root/submodule whitespace and compare unrelated resource fingerprints.
- [x] Commit only this required plan with the supplied Copilot trailers; leave all native implementation uncommitted.

### Task 5: Sign, deploy and verify r4

**Files:** only new `build\local-release\YouTube_32.67_mockup-alignment-r4-armeabi-v7a-signed.apk` and separate provenance/evidence.

- [x] Align/sign the ARM32 stable APK with existing local keystore (password file, never logged); verify identity/version/ABI/certificate/signature/SHA256.
- [x] Read fresh shared coordination state before every push/write, publish unique staging reservation `/data/local/tmp/youtube-home-mockup-r4-657b1c95.apk` and exact current authorization/waiver. Never alter a peer lock or protected path.
- [x] Record foreground before install; push only verified APK, compare remote hash, install `pm install -r` (supported stdin fallback omits a trailing `-`).
- [x] Verify Success, installed base APK SHA256 and new lastUpdateTime.
- [ ] Device visual QA deferred: Google TV, not SmartTube, was foreground before installation. Do not restore/launch SmartTube, navigate or capture the other app. Native visual fidelity remains unverified.
- [x] Persist evidence, release only own acquired lock, leave final validation in progress for parent review; explicitly list any remaining visual limits.

## Self-review

All literal corrections map to Tasks 2–3; production/data, routed focus and full renderer verification map to Task 4; fixed values, compatibility, preservation and current deployment waiver map to Tasks 1 and 5. No new styling proposal or reapproval is required. Font instancing is build-time only. Tests cannot substitute for physical-TV visual evidence.

## Execution findings and evidence

- Actual Home is `YouTubeContentService` → `BrowseService2` → `BaseMediaGroup` → Kotlin `WrapperMediaItem`/`BaseMediaItem`, not the legacy Java factories tested by r3. The base implementation omitted browse metadata and returned `subTitle` as author. TV's default video renderer also left its dedicated creator row unexposed. The committed `2025.07.30_home.json` and `2025.04.06_home.json` confirm that separate row contract; the regression excerpt is `smarttubetv\src\test\resources\browse\home-tv-tile.json`. Only default video tiles with a dedicated single-item creator row use it; single combined subtitles remain unsplit. Channel-linked tile/lockup text and real video fields are also supported.
- `Video`, `SimpleMediaItem` and existing provider sync/string paths now retain structured values. Historical string formats remain accepted; no detail-request fanout was introduced.
- Leanback row-heading XML explicitly requests condensed text; r3 only assigned system aliases to card labels. Browse now assigns actual licensed static Roboto 400/500/600/700 instances, verified sfnt width/weight and real glyph advances, with no global font hook or search/player changes. Image appearance alone was not used to identify a family.
- The shared native title layout, not the rail layout, owned the misplaced avatar/logo/search. Browse mode rearranges the same callback-bearing account and date/time widgets and prevents later visibility/title/preference updates from resurrecting duplicate branding/search.
- The old collapsed rail's unequal remaining space placed 24dp glyphs 4dp left of centre. Reference paths, 1.7-unit strokes, balanced padding, 14dp outer inset, 46dp dock, 34dp rows, 5dp gaps and reference colours replace the old solid glyphs/selection colours. Content inset and five roots/You children remain unchanged.
- The proposed extra opaque info-wrapper defect was **not confirmed**: the checked-in Leanback implementation owns the same info-area view. Clearing through its public API and asserting the real composite tree protects against opacity regressions without falsely claiming a discovered hidden wrapper. The actual r3 discrepancies were missing thumbnail glass inset/normal border and a weaker vertical sheen; r4 uses a visible inset/rim, reference diagonal sheen and selected metadata divider. Approved wallpaper/tint alphas stay 77/133/153; native zoom and total card width stay unchanged. Device frosting appearance still requires visual QA.
- Final combined run: **65 tests passed**, release assembled, lint **0 errors / 240 warnings / 1 information**. One warning above the prior 239 baseline is `SetTextI18n` for the proper-name YouTube wordmark; no lint rule was suppressed or weakened. All 28 unrelated resource fingerprints and 15 prior r2/r3 artifacts/provenance files match.
- Signed ARM32 r4: `build\local-release\YouTube_32.67_mockup-alignment-r4-armeabi-v7a-signed.apk`, SHA256 `a87f3157386189978d7e76febecbaa26bbd4dffd0f95c148fdbb4dea5fd07fbe`, certificate `d0c0c748272cf19b518ac19a8d1f384a47a1db5163c0d081c1b8b11180c66752`. Stable 32.67/code 2457/minSdk17, v1/v2/v3 verified.
- One push and direct `pm install -r` succeeded. Installed `base.apk` SHA256 matches r4; device lastUpdateTime is `2026-10-25 11:21:35`. Own lock was acquired nonblockingly and archived; no peer acknowledgement was invented, peer files/locks and shared ADB were preserved.
- Google TV was foreground before installation. No app launch, TV navigation, screenshot of another app, playback/settings/default-Home/account change or other-app interference was performed. No r4 visual screenshot or visible-fidelity claim exists.
- Durable exact commands/results, source hashes and package/deployment evidence: `build\local-release\r4-final-validation-3.log`, `r4-test-counts.json`, `r4-font-evidence.json`, `r4-change-manifest.json`, `r4-build-provenance.json`, `r4-tv-deployment.json`, `r4-tv-install-verification.log`, and `r4-shared-state-latest.json`. Existing approved reference, r3 screenshot and browser comparison were not modified.
