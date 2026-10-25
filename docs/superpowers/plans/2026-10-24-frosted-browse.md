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

- [ ] Record SHA-256 for all baseline modified files under ignored `build\local-release` and retain status/fingerprint in this plan.
- [ ] Extend presenter tests to require genuine expanded measurement, not just maxLines:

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

- [ ] Add metadata binding tests using explicit `Video.author` and a MediaItem with optional browse metadata; ensure a combined subtitle never becomes guessed stats, and rebinding a missing-field item clears previous text.
- [ ] Run targeted tests using the environment and command in Task 5. Expected initial failure: collapsed line limits or absent separate stats.

## Task 2: Retain reliable metadata and implement wrapping

- [ ] Add this compatible optional contract to `MediaItem`:

```java
default CharSequence getBrowseMetadata() {
    return null;
}
```

- [ ] In `YouTubeMediaItem` retain a `CharSequence mBrowseMetadata`, return it from the accessor and assign for `VideoItem`/`TileItem` with `YouTubeHelper.createInfo(viewsText, publishedText, upcomingText)`. Leave combined `mSecondTitle` unchanged. Do not split localized text, interpret timestamps or fetch details.
- [ ] Add a browse-only stats TextView below `content_text`, using 12sp normal sans-serif and wrapped text. Bind `video.getTitleFull()`, explicit `video.author`/`mediaItem.getAuthor()` without extraction heuristics, and `mediaItem.getBrowseMetadata()`. Hide empty uploader and stats.
- [ ] Selection uses the supplied `selected` parameter because the parent hook runs before `super.setSelected`. Reset singleLine/minLines/maxLines explicitly:

```java
title.setSingleLine(false);
title.setMinLines(selected ? 1 : 2);
title.setMaxLines(selected ? Integer.MAX_VALUE : 2);
title.setEllipsize(null);
content.setSingleLine(false);
content.setMinLines(1);
content.setMaxLines(selected ? Integer.MAX_VALUE : 1);
content.setEllipsize(null);
stats.setVisibility(selected && !TextUtils.isEmpty(stats.getText()) ? View.VISIBLE : View.GONE);
card.requestLayout();
```

- [ ] Clear metadata and uploader on unbind/rebind. Keep generic presenter source unchanged unless a protected factory is essential. Keep foreground outline above the whole card.
- [ ] Run presenter tests and verify generic appearance, 16:9 width rules, selected growth, missing fields and recycling.

## Task 3: Implement bounded, aligned frost

- [ ] Generate the two images from the explicitly authorized `red-lines.jpg` using installed Pillow:

```python
from PIL import Image, ImageOps, ImageFilter
image = ImageOps.fit(Image.open(source).convert("RGB"), (960, 540))
image.save(original, quality=95)
image.filter(ImageFilter.GaussianBlur(7)).save(blurred, quality=95)
```

- [ ] Decode once in a `BrowseBackdrop` owned by `BrowseNavigationLayout`; use ARGB_8888 at native resource dimensions. The pair is 4,147,200 bytes. Package resources as nodpi.
- [ ] Draw root black, then centre-cropped original at alpha 77/255. Draw cards with rounded clipping, black base, the blurred image at the same alpha, tint RGB(20,13,21) at alpha 133/255 normal or 153/255 selected, and a faint top sheen.
- [ ] Reuse Matrix/Path/Paint/RectF objects. Accumulate every ancestor matrix, offset and parent scroll, invert the full card-to-root transform, concatenate it before drawing the root-sized backdrop. No per-frame bitmaps or filtering. Invalidate backdrop each root pre-draw so stationary cards follow ancestor scrolling/transforms.
- [ ] Add rendering tests comparing sampled pixels before/after card and ancestor translation/scale/scroll, and compare root/normal/selected alpha composition within JPEG/rounding tolerance. Assert two cards share the same bitmap pair.
- [ ] Run API 17 and 28 backdrop/presenter tests. Use actual raster output where supported, explicitly distinguish any Robolectric renderer limitation.

## Task 4: Float the dock and validate real row layout

- [ ] Keep 64dp content inset and 64/224dp rail widths. Make content transparent. Put existing rail in a rounded, dark ScrollView that wraps its contents vertically, is centred, and fits short viewports. Do not change destination listeners or focus/account behavior.
- [ ] Add short viewport/expanded You/RTL tests and run existing navigation regressions.
- [ ] Build a real ListRowPresenter/HorizontalGridView measurement fixture using browse cards. Verify expanding a selected card increases row height, subsequent rows move below it, and long content scrolls rather than overlays. If the default first-child row size is fixed, set WRAP_CONTENT only for browse rows through a browse-specific presenter; do not globally change generic row presenters.
- [ ] Preserve native SMALL focus animation without an additional animator. Validate focus/scroll reachability in local Robolectric fixtures; physical TV verification remains pending.

## Task 5: Regressions, release and signing

- [ ] Run smallest tests first in each fresh PowerShell:

```powershell
$env:JAVA_HOME='A:\CopilotScratch\SmartTube\build\local-tools\microsoft-jdk-17-arm64\jdk-17.0.20.1+1'
$env:ANDROID_HOME='A:\Android\SDK'
$env:GRADLE_USER_HOME='A:\CopilotScratch\SmartTube\build\gradle-user-home'
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseVideoCardPresenterTest' --tests '*BrowseBackdropTest' -I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain
```

- [ ] Run final regressions, stable assembly and lint together:

```powershell
.\gradlew.bat :common:testStstableReleaseUnitTest --tests '*CompactBrowseSectionsTest' :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigation*Test' --tests '*BrowseVideoCardPresenterTest' --tests '*BrowseBackdropTest' :smarttubetv:assembleStstableRelease :smarttubetv:lintStstableRelease -I .\build\local-tools\arm-java.init.gradle --offline --no-daemon --console=plain
```

- [ ] Run `git -c core.whitespace=cr-at-eol --no-pager diff --check`. Count JUnit XML tests/failures and record report paths. Compare every baseline file SHA-256.
- [ ] Zipalign the ARM32 release APK into a distinct r3 file; sign with existing alias `smarttube-local` using apksigner `--ks-pass file:<password path>` (never print password). Verify signature and SHA-256 certificate `d0c0c748272cf19b518ac19a8d1f384a47a1db5163c0d081c1b8b11180c66752`.
- [ ] Verify package `org.smarttube.stable`, version `32.67`, code `2457`, ABI `armeabi-v7a` using aapt/APK archive contents. Write distinct r3 provenance; leave r2 APK/provenance intact.
- [ ] Report source paths, exact commands/results, artifact hash/certificate/version/ABI, limitations and pending physical-TV verification. Mark plan/native tracking complete only after successful local delivery, leaving orchestrator check pending.

## Plan self-review

Coverage: wallpaper/frost → Task 3; typography/wrapping/metadata/recycling → Tasks 1–2; dock/navigation/measurement/reachability → Task 4; boundaries/legacy API/memory and transforms → Tasks 2–4; local regression/build/signing/preserved dirt → Task 5. No new settings, dependencies, portrait cards, ticker, reading panel or second zoom. Names and optional metadata contract are consistent across tasks.
