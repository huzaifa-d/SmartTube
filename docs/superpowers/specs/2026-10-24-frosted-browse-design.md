# Frosted browse cards: option A

Date: 2026-10-24

Status: Visual option A approved for implementation at 50% tile frost and 30%
wallpaper opacity. Written specification awaiting user review.

## Approved direction

Use the full-wrapping, growing-card design from `home-frosted-a.html`, not the
rejected portrait/two-row experiment. Preserve the existing native browse
destinations, account gates, content loading, recommendation order, playback,
settings, thumbnail previews and UI-scale preferences.

Assumption awaiting written-spec approval: the desktop controls were design
tools only. Ship the approved values as fixed browse styling, without adding
in-app frost/opacity settings or a new preference store.
Search results, player recommendations, Shorts and channel cards retain their
existing presenters.

## Appearance

- Use the user-supplied `Red Lines.jpg` as a screen-aligned, centre-cropped browse
  wallpaper, composited over black at 30% opacity.
- Video thumbnails remain 16:9 and keep the existing card-width/UI-scale rules.
- Give ordinary browse video cards rounded frosted backgrounds. Match the
  preview's 50% frost: a 14-screen-pixel blur at 1920-pixel screen width, dark
  tint at 52% opacity normally and 60% when selected, and a faint top-edge sheen.
- Keep normal-width Android sans-serif/Roboto typography, with medium titles and
  smaller, high-contrast uploader/metadata text. Do not copy proprietary fonts.
- Keep the existing five left-panel icons and expandable You destinations.
  Present their existing controls in a compact rounded dark dock over the
  wallpaper, retaining label expansion, focus routing and content margins.
- Draw a white focus outline around the whole selected card, including its
  expanded information region, above the card contents rather than behind the
  thumbnail.

## Selection and text

Selection means the video currently selected by the TV remote.

- An unselected card shows a two-line title and a single uploader line, without
  ellipsis characters. Clipped text is completed when the card is selected.
- The selected title and uploader wrap in full. Do not use marquee text, a
  separate reading panel, a portrait card or a two-row tile.
- Show views and publication information in a separate, wrapping metadata view
  only on the selected card. Hide this view on deselection and when recycling.
  The uploader must not consume its line or prevent it from being read.
- Use actual provider metadata. Some feeds provide relative publication text
  rather than an absolute calendar date; retain that text when no calendar date
  is available. Never fabricate dates/counts or request every video's details
  merely to fill a card.
- The current generic presenter binds a combined `getSecondTitle()` subtitle,
  not separate uploader, views and publication fields. `MediaItem` has no
  structured view-count accessor, and `getProductionDate()` returns provider
  text, not a guaranteed calendar date (some feeds combine views/publication).
  Preserve separately available provider fields through the existing feed/data
  path where needed for browse cards, without changing generic presentation.
  Do not guess fields by splitting ambiguous localized subtitles. Show only
  reliably identified uploader/metadata fields; omit unavailable fields and
  hide an empty metadata view.
- Preserve the native Leanback small-focus zoom (110%) rather than introducing
  a second focus animator to reproduce the browser's 107% zoom. This is a
  proposed native adaptation of the growing-card interaction, not an already
  approved percentage; it requires written-spec approval.
- Allow the card/info region and its containing row to measure expanded text.
  Do not cover subsequent rows or alter video order.

## Rendering and compatibility

Keep minSdk 17 support. Do not depend on Android 12 RenderEffect or deprecated
RenderScript for real-time backdrop filtering.

Proposed rendering approach, to be validated during implementation: the
wallpaper is fixed, so package an appropriately resized original image and
a pre-blurred version. Decode one shared pair per browse root, not one per card.
The card background samples the blurred wallpaper using its position relative
to the browse root, then applies the approved tint, sheen and rounded clipping.
Account for scrolling and focus transforms so the frosted image remains aligned
with the wallpaper. Do not blur thumbnails, text or entire card contents.

The browse root owns these drawables/bitmaps for its normal view lifetime.
Avoid per-frame bitmap allocation or blur work. Rounded image clipping retains
the existing API-21 guard; the frosted background itself must draw on API 17.
The current browse presenter uses solid backgrounds and fixed title/subtitle
line limits. Frost sampling, selected text expansion and row remeasurement are
new requirements, not capabilities verified in the current implementation.
Verify that opaque content/rail backgrounds do not obscure the wallpaper and
that expanded rows remain fully reachable by remote navigation and scrolling,
including when their text exceeds the viewport height.

## Boundaries and errors

Reuse `BrowseVideoCardPresenter`, the current browse navigation layout and the
existing data/presenter paths. Do not change the generic `VideoCardPresenter`
appearance or global focus resources.

Preserve the PageRow routing correction (`HEADERS_HIDDEN` with the native header
dock hidden), the password/account gate ordering, existing stored pins and all
unrelated branding edits.

Missing provider fields are absent, not invented or represented by placeholder
counts/dates. Existing feed/loading/image errors keep their current handling.
Packaged wallpaper resources must be verified at build time and in rendering
tests.

## Verification and delivery

Add focused tests for selected/unselected title limits, real uploader/metadata
separation, missing metadata, recycling and full text with long uploader names.
Check that default/search/player presenters retain their existing behavior.

Test wallpaper/tint opacity, shared decoding and aligned backdrop rendering on
API 17 and 28, including scrolling/focus transforms. Extend navigation tests for
the floating dock without changing its routing invariants.

Run the existing browse/account-lock regressions, stable release unit tests,
stable release assembly and stable lint using the established ARM Java 17
toolchain and test-only Java 11 workaround. Sign and verify an update APK using
the existing local signing key; never expose its password or change identity.

The visual direction is approved, but this written specification must be
reviewed and approved before writing the implementation plan or changing app
code. No frosted-card implementation or build verification is claimed here.
After that approval, delivery covers source implementation and a locally
verified build.
The TV was explicitly paused and is shared with another session. Do not connect
to or modify it, capture it, upload an APK or install an update without fresh
clearance and the existing shared intent/acknowledgement plus atomic-lock
protocol. Local tests/build success alone is not physical-TV verification.
