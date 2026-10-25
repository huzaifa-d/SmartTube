# Frosted Browse Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver option A landscape browse cards at fixed 50% frost over the user's 30% wallpaper, with fully readable selected text and a locally verified update APK.

**Architecture:** The existing browse root owns one original/blurred wallpaper pair. Browse-only card drawables cancel the complete card-to-root transform before sampling the shared blurred backdrop; thumbnails and text remain sharp. The existing presenter controls wrapping and a separate selected metadata view, with backward-compatible optional provider fields and no changes to generic presentation.

**Tech Stack:** Android API 17+, Java 8, existing Leanback/Glide, Pillow asset preparation, Robolectric API 17/28, existing Gradle ARM JDK 17 build and Java 11 test workaround.

---

## Execution constraints and baseline

Written specification approved by the user after its original status text; fixed values and native 110% zoom are approved. This fresh worker executes inline because the two execution skills named in the template are unavailable and nested delegation is explicitly prohibited. No further execution-mode question is necessary.

Baseline branch: `fix/validate-tls-certificates`. Baseline binary diff fingerprint: `a9485bfd79289f0bb7cc36beb0515d4abe475ef4`. Preserve the 28 branding modifications and `.superpowers` directory byte-for-byte. Do not stage or commit implementation. A documentation-only plan commit isolates this path, with the required trailers. No TV, ADB, remote upload, deployment, server or shared coordination operations.

## File responsibilities

- Create `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseBackdrop.java`: shared decoding, centre crop, transform-aware background drawables and fixed tint/sheen.
- Create `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseImageCardView.java`: browse-only ordinary TextViews replacing the shared marquee labels, with parent-layout space reserved for native focus overflow.
- Create `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseCardNavigation.java`: page an oversized selected card through its existing vertical grid before allowing row navigation.
- Modify `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\VideoCardPresenter.java`: one protected card factory, default implementation identical to the original anonymous card.
- Create `smarttubetv\src\main\res\drawable-nodpi\browse_wallpaper.jpg` and `browse_wallpaper_blurred.jpg`: 960×540 centre crop and preblurred Gaussian radius 7 (14 screen pixels at 1920 width).
- Modify `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationLayout.java`: root ownership, transparent content and rounded compact scrolling rail.
- Modify `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenter.java`: wrapping title/uploader, separate stats, clear recycled fields, foreground outline and shared backdrop lookup.
- Modify `MediaServiceCore\mediaserviceinterfaces\src\main\java\com\liskovsoft\mediaserviceinterfaces\data\MediaItem.java`: default nullable browse metadata accessor, compatible with existing implementations.
- Modify `MediaServiceCore\youtubeapi\src\main\java\com\liskovsoft\youtubeapi\service\data\YouTubeMediaItem.java`: retain separately identified views/publication/upcoming text for VideoItem/TileItem only.
- Modify `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenterTest.java`: selection, binding/recycling, measurement and unchanged generic presenter tests.
- Create `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseBackdropTest.java`: real software rendering, transform alignment, shared resources and opacity.
- Modify `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationLayoutTest.java`: compact dock, short viewport/RTL and existing routing.
- Create narrowly scoped browse row presenter only if actual Leanback measurement tests demonstrate it is necessary. Preserve existing `HEADERS_HIDDEN`, hidden native dock, routing, SMALL zoom, previews and badges.

## Task 1: Pin the invariants and preserve dirt

- [x] Record SHA-256 for all baseline modified files under ignored `build\local-release` and retain status/fingerprint in this plan.
- [x] Extend presenter tests to require genuine expanded measurement, not just maxLines:

```java
card.setMainImageDimensions(240, 135);
title.setText("A very long title repeated until it occupies more than two lines");
card.setSelected(false);
card.measure(0, 0);
int collapsed = card.getMeasuredHeight();
card.setSelected(true);
card.measure(0, 0);
assertTrue(card.getMeasuredHeight() > collapsed);
assertTrue(title.getLineCount() > 2);
assertNull(title.getEllipsize());
```

- [x] Add metadata binding tests using explicit `Video.author` and a MediaItem with optional browse metadata; ensure a combined subtitle never becomes guessed stats, and rebinding a missing-field item clears previous text.
- [x] Run targeted tests using the environment and command in Task 5. Expected initial failure: collapsed line limits or absent separate stats.

## Task 2: Retain reliable metadata and implement wrapping

- [x] Add this compatible optional contract to `MediaItem`:

```java
default CharSequence getBrowseMetadata() {
    return null;
}
```

- [x] In `YouTubeMediaItem` retain a `CharSequence mBrowseMetadata`, return it from the accessor and assign for `VideoItem`/`TileItem` with `YouTubeHelper.createInfo(viewsText, publishedText, upcomingText)`. Leave combined `mSecondTitle` unchanged. Do not split localized text, interpret timestamps or fetch details.
- [x] Add a browse-only stats TextView below `content_text`, using 12sp normal sans-serif and wrapped text. Bind `video.getTitleFull()`, explicit `video.author`/`mediaItem.getAuthor()` without extraction heuristics, and `mediaItem.getBrowseMetadata()`. Hide empty uploader and stats.
- [x] Selection uses the supplied `selected` parameter because the parent hook runs before `super.setSelected`. Reset singleLine/minLines/maxLines explicitly:

```java
title.setSingleLine(false);
title.setMinLines(2);
title.setMaxLines(selected ? Integer.MAX_VALUE : 2);
title.setEllipsize(null);
content.setSingleLine(false);
content.setMinLines(1);
content.setMaxLines(selected ? Integer.MAX_VALUE : 1);
content.setEllipsize(null);
stats.setVisibility(selected && !TextUtils.isEmpty(stats.getText()) ? View.VISIBLE : View.GONE);
card.requestLayout();
```

- [x] Clear metadata and uploader on unbind/rebind. Keep generic presenter source unchanged unless a protected factory is essential. Keep foreground outline above the whole card.
- [x] Run presenter tests and verify generic appearance, 16:9 width rules, selected growth, missing fields and recycling.

## Task 3: Implement bounded, aligned frost

- [x] Generate the two images from the explicitly authorized `red-lines.jpg` using installed Pillow:

```python
from PIL import Image, ImageOps, ImageFilter
image = ImageOps.fit(Image.open(source).convert("RGB"), (960, 540))
image.save(original, quality=95)
image.filter(ImageFilter.GaussianBlur(7)).save(blurred, quality=95)
```

- [x] Decode once in a `BrowseBackdrop` owned by `BrowseNavigationLayout`; use ARGB_8888 at native resource dimensions. The pair is 4,147,200 bytes. Package resources as nodpi.
- [x] Draw root black, then centre-cropped original at alpha 77/255. Draw cards with rounded clipping, black base, the blurred image at the same alpha, tint RGB(20,13,21) at alpha 133/255 normal or 153/255 selected, and a faint top sheen.
- [x] Reuse Matrix/Paint/RectF objects. Accumulate every ancestor matrix, offset and parent scroll, invert the full card-to-root transform, and use that inverse in the blurred BitmapShader local matrix. Draw round rectangles instead of hardware clipPath, which is unavailable on API 17. No per-frame bitmaps or filtering. Check transforms at root pre-draw and invalidate only changed card backgrounds.
- [x] Add rendering tests comparing sampled pixels before/after card and ancestor translation/scale/scroll, and compare root/normal/selected alpha composition within JPEG/rounding tolerance. Assert two cards share the same bitmap pair.
- [x] Run API 17 and 28 backdrop/presenter tests. Use actual raster output where supported, explicitly distinguish any Robolectric renderer limitation.

## Task 4: Float the dock and validate real row layout

- [x] Keep 64dp content inset and 64/224dp rail widths. Make content transparent. Put existing rail in a rounded, dark ScrollView that wraps its contents vertically, is centred, and fits short viewports. Do not change destination listeners or focus/account behavior.
- [x] Add short viewport/expanded You/RTL tests and run existing navigation regressions.
- [x] Build a real ListRowView/HorizontalGridView measurement fixture using browse cards. Verify expanding a selected card increases row height, subsequent rows move below it, and long content scrolls rather than overlays. Existing rows already use WRAP_CONTENT; no row presenter change was needed.
- [x] Preserve native SMALL focus animation without an additional animator. Validate focus/scroll reachability in local Robolectric fixtures; physical TV verification remains pending.

## Task 5: Regressions, release and signing

- [x] Run smallest tests first in each fresh PowerShell:

```powershell
$env:JAVA_HOME='A:\CopilotScratch\SmartTube\build\local-tools\microsoft-jdk-17-arm64\jdk-17.0.20.1+1'
$env:ANDROID_HOME='A:\Android\SDK'
$env:GRADLE_USER_HOME='A:\CopilotScratch\SmartTube\build\gradle-user-home'
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseVideoCardPresenterTest' --tests '*BrowseBackdropTest' -I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain
```

- [x] Run final regressions, stable assembly and lint together:

```powershell
.\gradlew.bat :common:testStstableReleaseUnitTest --tests '*CompactBrowseSectionsTest' :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigation*Test' --tests '*BrowseVideoCardPresenterTest' --tests '*BrowseBackdropTest' :smarttubetv:assembleStstableRelease :smarttubetv:lintStstableRelease -I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain
```

- [x] Run `git -c core.whitespace=cr-at-eol --no-pager diff --check`. Count JUnit XML tests/failures and record report paths. Compare every baseline file SHA-256.
- [x] Zipalign the ARM32 release APK into a distinct r3 file; sign with existing alias `smarttube-local` using apksigner `--ks-pass file:<password path>` (never print password). Verify signature and SHA-256 certificate `d0c0c748272cf19b518ac19a8d1f384a47a1db5163c0d081c1b8b11180c66752`.
- [x] Verify package `org.smarttube.stable`, version `32.67`, code `2457`, ABI `armeabi-v7a` using aapt/APK archive contents. Write distinct r3 provenance; leave r2 APK/provenance intact.
- [x] Report source paths, exact commands/results, artifact hash/certificate/version/ABI, limitations and pending physical-TV verification. Mark plan/native tracking complete only after successful local delivery, leaving orchestrator check pending.

## Plan self-review

Coverage: wallpaper/frost → Task 3; typography/wrapping/metadata/recycling → Tasks 1–2; dock/navigation/measurement/reachability → Task 4; boundaries/legacy API/memory and transforms → Tasks 2–4; local regression/build/signing/preserved dirt → Task 5. No new settings, dependencies, portrait cards, ticker, reading panel or second zoom. Names and optional metadata contract are consistent across tasks.

## Implementation findings

- The shared `MarqueeTextViewCompat.setEllipsize(null)` is deliberately a no-op (including API 17). Browse therefore needs ordinary TextViews, not merely different line properties. The protected presenter factory preserves the generic card exactly; the browse subclass replaces only its own labels.
- Native focus scaling does not participate in layout measurement. Browse cards reserve top/bottom margin for the existing SMALL zoom so even extremely tall selected text does not overlap subsequent rows. This is not a second zoom animator.
- Robolectric 4.6's `ShadowStaticLayout` returns a single native line-break opportunity, and `ShadowCanvas` does not rasterize shaders. Measurement fixtures use paragraph boundaries to exercise real TextView/RelativeLayout/Leanback expanded geometry. The pixel harness independently evaluates actual production draw calls, shader transforms, alpha and rounded coverage. These are local JVM checks, not device-renderer or physical-TV verification.
- Initial targeted iterations exposed the marquee no-op, legacy raster alpha bookkeeping and measurement-fixture line-break limitation. Compilation and regression failures are retained in local build logs; only the final successful run is delivery evidence.

## Local delivery evidence

- Plan-only initial commit: `882399af7`. Implementation remains uncommitted, including two modified files inside the `MediaServiceCore` submodule. No native implementation commit, push or PR.
- Targeted command: Task 5's first command plus `--tests '*BrowseNavigationLayoutTest'`. Passed 36 tests. Log: `build\local-release\frosted-targeted-tests.log`.
- Final command: exactly Task 5's combined regression/assemble/lint command, with its listed environment. `BUILD SUCCESSFUL in 4m`, 806 tasks, 50 tests, zero failures/errors/skips. Suites: CompactBrowseSections 3; BrowseVideoCardPresenter 18; BrowseBackdrop 10; BrowseNavigationLayout 8; BrowseNavigationModel 7; BrowseNavigationRouting 4.
- Final log: `build\local-release\frosted-final-validation.log`. Test counts: `build\local-release\frosted-test-counts.json`. HTML reports: `common\build\reports\tests\testStstableReleaseUnitTest\index.html`, `smarttubetv\build\reports\tests\testStstableReleaseUnitTest\index.html`.
- Lint: zero errors, 239 warnings, one informational finding. Report: `smarttubetv\build\reports\lint-results-ststableRelease.html` (XML sibling). Root and `MediaServiceCore` whitespace checks pass.
- Signed APK: `build\local-release\YouTube_32.67_frosted-home-r3-armeabi-v7a-signed.apk`, 27,573,747 bytes. SHA-256: `c4df8f2a591b2a72f7a86a0dfd695fec1d8cbd28a27c7d97b61e374e26a8ff3b`.
- `zipalign -c -p 4` passes; `apksigner verify --verbose --print-certs` verifies v1/v2/v3 and the expected certificate above. `aapt dump badging` confirms `org.smarttube.stable`, version `32.67`/`2457`, minSdk 17, targetSdk 34, ARM32 `armeabi-v7a` only. Signing uses only `--ks-pass file:...`; repeating the same one-line password file as `--key-pass` incorrectly consumes a second line, so the successful command uses the tool's keystore-password reuse.
- Wallpaper resources are byte-identical inside the optimized APK (`res/ag.jpg`, `res/E6.jpg`). Full source file list and SHA-256 values: `build\local-release\frosted-home-r3-build-provenance.json`.
- All 28 baseline modified files retain their SHA-256 values. `.superpowers` was not touched. Old r2 APK SHA-256 remains `140a5863d63be631b2d74d832e7f3da38682549272a3017968ec7fb795eda390`; old provenance remains `95ff5abe4e4cc82f73a8a207247ec7ef01b3f9f71a641e88738740c480eeb4a8`.
- No TV/ADB/installation/screenshot/shared coordination/server operations. Physical-device natural wrapping, hardware-rendered frost and remote interaction verification remain pending. Local JVM geometry and actual-draw-call pixel sampling pass; the orchestrator's final check remains pending.
