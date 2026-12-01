# SmartTube project context

## Start here

This is `huzaifa-d/SmartTube`, a customized fork of `yuliskov/SmartTube`, not a
new app or a web frontend. It is an Android TV client controlled by a D-pad.
Preserve the existing feed, account, playback, settings, and accessibility paths.
Use native Java/Kotlin, Android views, Leanback, and the bundled ExoPlayer.

Read current code, tests, `git status`, and relevant diffs before editing.
Preserve user edits and deletions; never restore an older snapshot over them.
Keep changes scoped, state important assumptions, and clarify behavioral choices.
Do not treat old mockups, unchecked plan steps, or previous test results as proof
of current behavior. No unrelated cleanup or dependency upgrades.

## Repository map and compatibility

- `smarttubetv`: Android application, TV activities/fragments, presenters, native
  navigation, playback popup, resources, and Robolectric UI tests.
- `common`: shared presenters/controllers, preferences, `Video`/`SimpleMediaItem`,
  subtitle configuration, navigation sound, and associated tests.
- `MediaServiceCore`: separate Git submodule containing provider interfaces and
  Kotlin/Java YouTube metadata implementations. Its fork is
  `huzaifa-d/MediaServiceCore`; inspect its remotes before pushing.
- `SharedModules`: separate Git submodule, including shared utilities and
  `constants.gradle`. Do not modify shared dependencies incidentally.
- `leanback-1.0.0`, `fragment-1.1.0`, `exoplayer-amzn-2.10.6`: maintained local
  library forks. Editing an upstream Maven dependency will not change these.
- `settings.gradle` prefers sibling `..\SharedModules` and `..\MediaServiceCore`
  when present, otherwise the in-repository submodules. Check resolved locations,
  especially in worktrees. Initialize pinned submodules recursively on a fresh
  clone; do not update them to remote tips as a setup shortcut.
- Java source/target compatibility is 8; minimum Android API is 17. Guard newer
  APIs and retain old-Android-compatible drawing overloads and static fonts.
  Gradle uses JDK 17; legacy Robolectric tests use JDK 11 in the local setup.

## Native browse behavior to preserve

The current browse code is under
`smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv`.

- `ui\browse\BrowseNavigationModel` exposes six direct entries: Search, Home,
  Subscriptions, History, Playlists, Settings. The earlier expandable "You" group
  is superseded. The compact dock expands labels on focus without moving content.
- Preserve `BrowseFragment`'s `HEADERS_HIDDEN` PageRow routing and hidden native
  header dock. `HEADERS_DISABLED` breaks this Leanback fork's content routing.
  Preserve account/password gates and stored section preferences.
- `presenter\BrowseVideoCardPresenter`, `BrowseImageCardView`, `BrowseBackdrop`,
  `BrowseFonts`, and `BrowseFadingTitleView` implement the scoped frosted browse
  design. Do not restyle generic search/player card presenters globally.
  Browse uses bundled static Roboto. Unselected titles are one fading line;
  selected titles use up to two fading lines across the selected card width.
  There is no separate title strip above the grid.
- Selected cards show real channel avatar/name, then separate diamond-prefixed
  views and relative upload-age rows. Format count abbreviations as `111 M views`.
  Preserve localized text/spans; relative upload age is not a calendar date.
- `BrowseRowSizing` owns selected-first row alignment, focus-zoom space, and
  restoration when rows recycle. Moving right hides previous cards off-screen,
  showing two upcoming cards when available, without removing earlier items.
- **Left-navigation regression:** `BrowseNavigationLayout` must ask
  `focused.focusSearch(View.FOCUS_LEFT)` before opening the sidebar. A plain
  `FocusFinder` search of visible content misses off-screen previous items.
  Let Leanback materialize/scroll to them; a result equal to current focus may
  mean pending movement, not the first item. The sidebar is reachable at the
  actual left boundary. Test through the navigation wrapper, not just the grid.
- Preserve native focus zoom, previews, selection, long-click, RTL, and end-of-row
  behavior. Duration badges are rounded; actual `ShortsCardPresenter` thumbnails
  have rounder corners without changing portrait geometry.

## Metadata, playback, and subtitles

- Home metadata comes through Kotlin `CommonHelper.kt` and `WrapperMediaItem` in
  `MediaServiceCore`, not only legacy Java `YouTubeMediaItem`. Preserve explicit
  views/age through wrappers, `Video`, and `SimpleMediaItem`. Serialization changes
  append fields and continue reading older formats; `Video` currently has 28.
  Never invent channel identity or split ambiguous translated subtitles.
- `ui\browse\BrowseSelectedDetails` enriches only attached selected cards with
  missing details. It owns its Rx subscription, cancellation, binding/video-ID
  checks, and bounded cache of five browse fields. Do not use shared
  `MediaServiceManager.loadMetadata()` here: it can cancel playback's request.
  `BrowseChannelAvatars` handles avatars, not authoritative views/age lookup.
- `ui\playback\other\PlaybackSpeedMenu` has an accessible speedometer icon and
  `1x`, `1.2x`, `1.5x`, `1.7x`, `2x`, `2.2x`. Opening via the existing Up shortcut
  immediately applies and focuses 1.5x. The popup dismisses on selection/Back,
  not the main-controls timer. Preserve navigation-sound integration.
- Main playback controls default to one idle second while playing **and paused**.
  Keep loading/seeking, dialogs, suggested-video rows, and speed-popup behavior
  separate. The dislike count is hidden; the dislike button/action remains.
- `common`'s `SubtitleManager` configures genuine bundled static Google Sans,
  white 21sp base text, and a 60%-black window. Local ExoPlayer `SubtitleView` and
  `SubtitlePainter` draw one connected rounded box around the widest cue line:
  no per-line gaps, overlapping opacity, or replacement text-layout engine.
  Retain the font's OFL license and native wrapping/fallback/position controls.
- `PlayerData` migrates timeout and subtitle appearance once per profile when
  loaded. Do not reapply defaults after later customization or mark all profiles
  migrated when only one was loaded.
- Existing navigation feedback is in `common`'s `NavigationSound`, installed for
  activities/dialogs and the speed popup. Preserve system sound-setting respect,
  single feedback, and fallback focus movement. `ProgressBarManager` now uses
  `RotatingSquaresLoadingDrawable`, not the removed gyroscope drawable.

## Build and validation

Use the Gradle wrapper and the smallest affected test selectors. Local TV builds
use `StstableRelease` (`org.smarttube.stable`), not beta/F-Droid. CI in
`.github\workflows\CI.yml` builds beta on `master` or manual dispatch; a
`red-strikes` push alone does not establish a successful CI build.

On the existing Windows ARM workstation, the following setup was verified.
These SDK/JDK/cache/init-script files are local, ignored artifacts, **not**
dependencies shipped by a fresh clone. Check availability before using them;
do not silently install tools or assume another machine has these paths.

```powershell
$env:JAVA_HOME = "$PWD\build\local-tools\microsoft-jdk-17-arm64\jdk-17.0.20.1+1"
$env:ANDROID_HOME = 'A:\Android\SDK'
$env:GRADLE_USER_HOME = "$PWD\build\gradle-user-home"
$env:JAVA_TOOL_OPTIONS = '-XX:ActiveProcessorCount=2'
$flags = @(
  '-I', '.\build\local-tools\arm-java.init.gradle',
  '--offline', '--no-daemon', '--max-workers=1',
  '-Dorg.gradle.jvmargs=-Xmx2304m -XX:ActiveProcessorCount=2',
  '-Pkotlin.compiler.execution.strategy=in-process', '--console=plain'
)
.\gradlew.bat `
  :common:testStstableReleaseUnitTest `
  --tests '*PlayerUIControllerTest' --tests '*SubtitleManagerTest' `
  --tests '*PlayerAppearanceMigrationTest' --tests '*NavigationSoundTest' `
  :smarttubetv:testStstableReleaseUnitTest `
  --tests '*BrowseVideoCardPresenterTest' --tests '*BrowseChannelAvatarsTest' `
  --tests '*BrowseSelectedDetailsTest' --tests '*BrowseNavigationLayoutTest' `
  --tests '*BrowseNavigationRoutingTest' --tests '*EventsOverridePlaybackFragmentTest' `
  --tests '*PlaybackSpeedMenuTest' --tests '*PlaybackMetadataTest' `
  --tests '*RotatingSquaresLoadingDrawableTest' `
  :smarttubetv:assembleStstableRelease :smarttubetv:lintStstableRelease @flags
```

The local init script selects `build\local-tools\jdk-11.0.32.1+1\bin\java.exe`
for tests and a cached Windows protobuf compiler. On other machines, configure
equivalent test/runtime support rather than changing app dependencies to work
around host tooling. `--offline` requires a populated cache.
Run PowerShell environment setup and Gradle in the same process.

Test pitfalls: reset app preference singletons in profile-migration fixtures;
legacy Robolectric drawing tests may need direct `SubtitleView.dispatchDraw`
or the existing `DrawingViewGroupShadow`. Exercise actual outer navigation key
dispatch when checking the sidebar/row boundary. Expect no test failures or lint
errors; report existing warnings without disabling checks. Documentation-only
changes do not require rebuilding the APK.

## GitHub and physical-TV delivery

- Recheck dirty files and submodule state before staging. Ask which unrelated
  pending changes belong in a publication; do not use blanket `git add .`.
  Exclude browser/mock scratch directories, local tools, APKs, and signing files.
- Require fresh explicit authorization for each publication request. Publish
  changed provider commits to the user's fork **before** the root commit that
  references them; verify both remote branch heads and the submodule reference.
  Do not push upstream, force-push, or merge upstream as an incidental step.
- Use Windows backslash paths in this environment. If creating a worktree, use
  `SmartTube.<WorktreeName>`. Verify the active branch/remotes, not the dated
  handoff below, before publishing.
- TV connection, screenshots, install, launch, navigation, and settings changes
  are separate operations requiring appropriate user authorization. The TV can
  be shared; preserve what is displayed when only connecting/capturing.
  Use the project `connect-tv` skill when available. The previously used target
  was `10.0.0.72:5555`; confirm intended target and verify `get-state` is `device`.
  Always pass `adb -s`; never kill the shared ADB server or scan for other TVs.
- Missing root `keystore.properties` means Gradle release outputs are unsigned.
  Do not install those directly or substitute the standard debug key. For an
  authorized update, verify alignment and sign a distinct APK with the installed
  app's matching certificate. The existing local identity is documented in
  `docs\superpowers\plans\2026-10-24-youtube-inspired-home.md` (signing section).
  Keep keys/passwords out of Git and output. Use `--ks-pass file:<path>`; do not
  repeat a one-line password file as `--key-pass`.
- Preserve data with `adb install -r`; never uninstall or clear app data to bypass
  signature mismatch. Verify signed payload/signature, then the installed APK's
  SHA-256 using a rediscovered `pm path`. Version alone is insufficient because
  local updates can retain versionCode/versionName. An APK backup is not a data
  backup. Installation success is not physical visual verification.
- For screenshots, preserve PNG bytes via binary-safe capture/redirection, save
  outside product source, and inspect the image before claiming what it shows.

## Dated handoff: 2026-11-30

Reverify this snapshot before relying on it; it is not an instruction to switch
branches, deploy, or start pending work without a current request.

- Completed product work described above is published on `red-strikes`:
  SmartTube `16747247514ab1942e76973b9e5a1fbe6f1a1b93`, provider
  `180851b3eece34e5d951beda3c4895079a14b19f`. Both GitHub heads were verified.
  The combined selection above passed 140 tests, release assembly, and lint
  with zero errors; this was focused validation, not a claim about all tests.
- The matching build was installed data-preservingly on the TV as version
  `32.67` / code `2457`, package `org.smarttube.stable` (label `YouTube`).
  Installed-file checksum matched the signed release exactly. No post-update
  launch/navigation or visual acceptance check was performed.
- **Approved but not implemented:** narrow the speed popup from 156dp to 64dp,
  center icon/labels, reduce horizontal padding so `2.2x` fits, and retain row
  heights, six choices, right-side position, focus behavior, and dismissal.
- **Reported but not fixed:** cannot move from the on-screen keyboard to the
  app's search-suggestion chips above it (not the keyboard's word completions).
  Start with `SearchTagsActivity`, `SearchTagsFragmentBase`, the modified
  `ui\mod\leanback\search\SearchSupportFragment`, and local Leanback
  `SearchBar`/`SearchEditText`. Root cause and desired navigation were not yet
  verified; permission for the proposed live Up/Back test was not obtained.
- No official upstream release integration was performed in this work. Check
  current upstream evidence when asked; do not quote earlier "latest" versions.

Historical design context is in `docs\superpowers\specs`, especially
`2026-11-24-native-browse-subtitles-design.md`. Earlier October designs and
browser mocks contain superseded decisions; current implementation/tests and
subsequent explicit approvals take precedence. Some plans, mock assets, and the
local connection skill were intentionally left untracked; do not assume they
exist in a fresh clone or publish them incidentally.
