# Frosted Browse r5 Implementation Plan

> **For agentic workers:** Execute this approved plan inline; the user explicitly prohibits delegation. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Correct all eight approved r5 defects and deliver a signed, data-preserving TV package update without accessing the TV UI.

**Architecture:** Keep the existing native Browse/PageRow route and 110% focus zoom. Scope appearance to Browse; make row allocation independent of selection using measured full metadata envelopes, propagate nullable real channel images through the actual provider contracts, and replace the obsolete expandable rail model with six destinations.

**Tech Stack:** Android Java/Kotlin, local Leanback, Robolectric API 17/28, Glide, Gradle offline, Android SDK signing and ADB.

---

## Authority and assumptions

- The current eight requirements supersede older five-root/You, white-outline and white-heading instructions. No design questions or execution-mode questions remain.
- Preserve normal-width packaged OFL Roboto, wallpaper alpha 77, tile tint alphas 133/153, native zoom, account/password gates, saved data and generic presenters.
- Only the user inspects the TV. Permitted device operations are staging, package update and read-only package/hash verification. No launch, input, foreground probe, capture or force-stop.
- Preserve previous release files, all 28 unrelated branding resources, peer coordination state and the existing comparison server. Native changes remain uncommitted; commit only this plan.

## File map

- `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\widgets\browse\NavigateTitleView.java`: combined official branding, existing clock/account controls retained.
- `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseFonts.java`: muted scoped headings and duration badge fonts.
- `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseImageCardView.java`, `BrowseBackdrop.java`, `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenter.java`, `CustomListRowPresenter.java`: measured stable row envelope, full metadata, avatar binding and complete glass tree.
- `MediaServiceCore\mediaserviceinterfaces\src\main\java\com\liskovsoft\mediaserviceinterfaces\data\MediaItem.java`, actual Kotlin provider model/helper/wrappers, `common\src\main\java\com\liskovsoft\smartyoutubetv2\common\app\models\data\Video.java`, `SimpleMediaItem.java`: backward-compatible nullable channel avatar propagation.
- `BrowseNavigationModel.java`, `BrowseNavigationLayout.java`, `BrowseIcon.java`, `BrowseFragment.java` in the Browse package, and `common\src\main\java\com\liskovsoft\smartyoutubetv2\common\app\presenters\BrowsePresenter.java`: six roots, licensed cog, consistent routes/required sections without removing saved content.
- Existing `Browse*Test.java`, `BrowseVideoCardPresenterTest.java`, `CompactBrowseSectionsTest.java` and sanitized provider fixtures: real routed measurement, data/recycling, asset and compositing regressions.
- New `build\local-release\r5-*` evidence and `YouTube_32.67_home-polish-r5-armeabi-v7a-signed.apk`: separate provenance and installation proof.

## Task 1: Establish evidence and asset provenance

- [x] Capture source/artifact hashes and protected resource baseline before changing native code.
- [x] Read the approved local CSS and trace actual header, badge widget, focus wrapper, row measurement, provider avatar schema and foreground/dimmer draw tree.
- [x] Inspect authorized existing brand assets. If none contains the genuine combined dark logo, obtain the unchanged official asset from YouTube Brand Resources; document its usage terms and keep SmartTube's unofficial identity.
- [x] Obtain a standard licensed outline cog rather than inventing geometry.

## Task 2: Add failing regressions, then correct navigation/header/fonts

- [x] Replace obsolete You tests with exact `[SEARCH, HOME, SUBSCRIPTIONS, HISTORY, PLAYLISTS, SETTINGS]` assertions in both focused and collapsed states. Keep locked account and native PageRow route tests.
- [x] Add tests for genuine combined drawable proportions/accessibility, grey headings, actual duration widgets using normal-width Roboto, and cog centering.
- [x] Run the targeted tests and record the expected failures before implementation.
- [x] Remove You/Watch later from the rail model/controller only, retaining underlying content/settings. Set heading colour to the existing muted grey palette and duration typeface only in Browse card creation.
- [x] Replace approximate header/cog drawing with sourced assets, retaining original callback-bearing account and date widgets.

## Task 3: Add failing regressions, then correct provider/avatar/card measurement

- [x] Use real deserialized Kotlin TV tile and lockup models to assert embedded avatar extraction, nullable absence and preservation through copy/sync/string paths, including old serialized formats.
- [x] Exercise actual `CustomListRowPresenter` wrappers for multiple short/long cards and two rows. Assert row-two coordinates remain unchanged across repeated focus/layout/animation cycles and fully expanded text stays above row two.
- [x] Record failures, then replace selection-dependent `onLayout` margin writes with a data/width-derived full metadata allocation. Cache per data/width revision, not per frame; reserve native zoom extents independent of focus.
- [x] Bind embedded avatar URLs via existing Glide/image-service caching and circular transformation; clear recycled targets and use the standard placeholder/error mechanism. No video-detail request fanout.
- [x] Remove the foreground white outline, use approved scaled corner radii and inset thumbnail, and ensure info wrappers, row dimmers and shadow foregrounds do not cover frosting.
- [x] Assert avatar/uploader geometry, request model/cache/recycling and focused/unfocused composite draw tree. Explicitly distinguish JVM shader rasterization limitations from TV visual evidence.

## Task 4: Validate, build and sign

- [x] Run targeted regressions first, then the combined common/navigation/card/backdrop/header suite plus every new test, `assembleStstableRelease` and `lintStstableRelease`.
- [x] For every Gradle command set the supplied JDK17, Android SDK and local Gradle home, and use `-I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain`.
- [x] Check root and MediaServiceCore whitespace with `git -c core.whitespace=cr-at-eol --no-pager diff --check`; verify all protected baseline hashes and old r4 APK.
- [x] Align and sign only the new r5 artifact using SDK35 and the existing password file. Verify certificate `d0c0c748272cf19b518ac19a8d1f384a47a1db5163c0d081c1b8b11180c66752`, signatures, alignment, stable identity/version2457 and ARM32 ABI.
- [x] Persist exact results, counts, source hashes and provenance. Commit only this plan with the required trailers.

## Task 5: Install without TV inspection

- [x] Read fresh `A:\CopilotScratch\TV-Coordination\10.0.0.72-5555` state before staging. Publish truthful current user authorization, own unique path and advisory-lock handling; acquire own lock only if absent, never modify a peer lock.
- [x] Push verified r5 once to `/data/local/tmp/youtube-home-polish-r5-657b1c95.apk`, compare remote hash, and run data-preserving `pm install -r`.
- [x] Require `Success`, installed base APK hash equality and updated `lastUpdateTime`; version alone is insufficient.
- [x] Release only an acquired own lock and persist package/coordination evidence. Leave the staged own installer. Do not launch, navigate, capture or inspect TV visuals.
- [x] Mark worker stages complete and leave `r5-main-check` pending for the parent. Report each correction, test/build/sign/install proof and the user's exclusive visual-inspection ownership.

## Execution evidence

- Final combined validation: **80 tests, zero failures/errors/skips**, release assembly and lint successful in 7m 53s. Lint: **0 errors, 239 warnings, 1 informational item** (baseline 240 warnings).
- Real CustomListRowPresenter focus regression: 21 animation/layout cycles per API17/28 configuration, stable second-row coordinates; cached duplicate insertion preserves the largest final envelope, and a taller data update changes allocation only once.
- A provider round-trip regression caught a missing tenth serializer placeholder and now verifies current 10-field and historical 7/9-field Kotlin records, plus current 26-field/historical 25-field Video records.
- Actual Glide request/recycling tests and a 51-channel fixture prove a 50-channel maximum batch, one active request, deduplication, cache reuse and cancellation. Production TV tile fixtures assert linked channel ID propagation.
- Source official logo SHA256: `1bc961a4149125ae68018ca083f25abf254bd689606c1aac9354eff750384ac1`. AAPT lossless palette optimization changes PNG encoding/transparent RGB, not dimensions, opacity or composited artwork; dark/light composite equality is recorded separately.
- New signed artifact: `build\local-release\YouTube_32.67_home-polish-r5-armeabi-v7a-signed.apk`, SHA256 `c0a5fd252cc27016357b3b573ff14d0f34a26bee5270b5aa9e815e2d29839f27`; verified v1/v2/v3 signatures, alignment, stable package/version2457, minSdk17 and only `armeabi-v7a`.
- One push and `pm install -r` returned **Success**. Installed base APK SHA256 matches the signed artifact. `lastUpdateTime` advanced from `2026-10-25 11:21:35` to `2026-10-25 12:44:36`; `firstInstallTime` is unchanged.
- Fresh coordination snapshots and own atomic lock acquisition/release are recorded. No peer acknowledgement was claimed, no peer lock/file was altered, and no shared ADB restart/disconnect occurred.
- All 28 protected branding resources and 81 previous artifact/evidence files remain hash-identical. Native implementation stays uncommitted; no GitHub push.
- Evidence: `build\local-release\r5-repairs.json`, `r5-validation.json`, `r5-test-results`, `r5-change-manifest.json`, `r5-signed-provenance.json`, `r5-packaged-logo-evidence.json`, `r5-deployment.json` and `r5-deployment-commands.json`.
- **No TV launch, force-stop, navigation/input, foreground query, UI dump, playback or screen capture was performed. JVM render/layout evidence does not prove physical-TV frosting; visual inspection remains exclusively the user's.**

## Self-review

Requirements 1/2/4/7/8 map to Task 2; 3/5/6 map to Task 3. Asset provenance and protected state map to Task 1. Test/build/signature correctness maps to Task 4, and restricted deployment maps to Task 5. No new dependency, redesign, QA agent, GitHub push or native implementation commit is authorized.
