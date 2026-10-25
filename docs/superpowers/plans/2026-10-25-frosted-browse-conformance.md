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
- [ ] Trace inflation, actual info-area ownership and row-header typography; record confirmed causes with final evidence.

### Task 2: Correct provider metadata, copy and recycling

**Files:** `BaseMediaItem.kt`, `MediaItemImpl.kt`, browse presenter tests, directly related provider serialization if required.

- [ ] Add regression using real deserialized production `ItemWrapper`/`WrapperMediaItem`, not an accessor-only proxy: assert `Video.from(item)` and `Video.from(video)` retain uploader and views/publication.
- [ ] Expose `userName` rather than incorrectly using `subTitle` as author; implement `getBrowseMetadata()` from `viewCountText`, `publishedTime`, `upcomingEventText`.
- [ ] Preserve reliable structured values across existing metadata sync/string round-trip; accept historical seven-field strings without guessing.
- [ ] Verify missing fields/rebinding/deselection clear recycled author/stats and generic subtitle remains unchanged.

### Task 3: Correct browse-only rendering and header

**Files:** new browse font helper/static font assets and OFL; `BrowseVideoCardPresenter.java`, `BrowseImageCardView.java`, `BrowseNavigationLayout.java`, new scoped icon drawable; `NavigateTitleView.java` scoped browse mode.

- [ ] Instance local licensed Roboto at width 100, regular/medium/semibold/bold as needed; inspect static sfnt tables/metrics and retain OFL.
- [ ] Apply actual assets after browse inflation/binding, including section headings, without touching search/player.
- [ ] Arrange existing title children in browse mode: reference red play glyph plus YouTube left; existing date/time and account right; hide top search and avoid resurrection during preference/visibility updates.
- [ ] Preserve avatar click/long-click, locale/date/time preferences, optional language/PiP controls and rail search focus access.
- [ ] Use original SVG paths/stroke width 1.7, reference selected `#f6f6f6`/`#111`, dock `#202126d9`, inset/padding/gaps scaled into existing native rail width. Equal collapsed horizontal padding centres icons; keep expanded labels/children and short-screen scroll/RTL.
- [ ] Clear the actual Leanback info area as well as replacement text container; match approved tint/sheen and whole-card outline without changing opacity to conceal a compositing bug.

### Task 4: Meaningful regressions and release validation

**Files:** browse presenter/navigation/backdrop tests, new focused production/header regressions; ignored build logs.

- [ ] Exercise `CustomListRowPresenter` and its real wrapper/focus selection, full card background/info ownership, header tree and callback preservation.
- [ ] Assert compatible packaged font identity/tables/width metrics in addition to assigned view typefaces. Legacy Robolectric cannot prove native glyph rasterization, natural line breaks or shader pixels: report this and validate on TV when authorized context permits.
- [ ] Run targeted tests first with established JAVA_HOME/ANDROID_HOME/GRADLE_USER_HOME and `-I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain`.
- [ ] Run combined common compact sections, all browse regressions, `:smarttubetv:assembleStstableRelease` and `:smarttubetv:lintStstableRelease`; retain exact test counts and reports.
- [ ] Check root/submodule whitespace and compare unrelated resource fingerprints.
- [ ] Commit only this required plan with the supplied Copilot trailers; leave all native implementation uncommitted.

### Task 5: Sign, deploy and verify r4

**Files:** only new `build\local-release\YouTube_32.67_mockup-alignment-r4-armeabi-v7a-signed.apk` and separate provenance/evidence.

- [ ] Align/sign the ARM32 stable APK with existing local keystore (password file, never logged); verify identity/version/ABI/certificate/signature/SHA256.
- [ ] Read fresh shared coordination state before every push/write, publish unique staging reservation `/data/local/tmp/youtube-home-mockup-r4-657b1c95.apk` and exact current authorization/waiver. Never alter a peer lock or protected path.
- [ ] Record foreground before install; push only verified APK, compare remote hash, install `pm install -r` (supported stdin fallback omits a trailing `-`).
- [ ] Verify Success, installed base APK SHA256 and new lastUpdateTime.
- [ ] Restore SmartTube only if already foreground before install. Capture screenshots directly to local files, inspect selected metadata/frost/header and expanded rail, without navigating another app or changing settings/playback/account.
- [ ] Persist evidence, release only own acquired lock, leave final validation in progress for parent review; explicitly list any remaining visual limits.

## Self-review

All literal corrections map to Tasks 2–3; production/data, routed focus and full renderer verification map to Task 4; fixed values, compatibility, preservation and current deployment waiver map to Tasks 1 and 5. No new styling proposal or reapproval is required. Font instancing is build-time only. Tests cannot substitute for physical-TV visual evidence.
