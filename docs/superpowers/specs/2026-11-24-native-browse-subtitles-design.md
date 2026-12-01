# Native browse details, playback controls, and subtitles

## Intent and evidence

Restore consistent channel details on selected TV browse tiles, improve the information layout and forward navigation, and simplify playback subtitles and controls without replacing the native UI.

The captured broken Janaab-e-Aali tile lacked the channel avatar/name row and combined the channel, views, and upload age in one metadata string. The working Memu Aagamu tile showed an avatar/name above a divider and views/age below it.

The legacy Java TV `Metadata` model returns no author and concatenates generic metadata lines. The actual Kotlin Home provider already identifies linked or dedicated creator rows, but intentionally leaves single ambiguous combined rows unidentified. `BrowseVideoCardPresenter` hides its uploader when no author is supplied and does not request channel details in that case. The fix must cover the actual Kotlin provider and resolve missing identity rather than indiscriminately split translated strings.

The current subtitle defaults are yellow on a translucent background, 30sp, with a bold system typeface. The native painter applies per-line background spans. Existing saved settings can preserve the old appearance even if defaults change.

## Agreed goals

### Browse tiles

- Restore a real channel name and avatar for selected tiles, retaining the existing avatar lookup and fallback behaviour.
- Keep the channel row and divider above the metadata.
- Show views on one line and the existing upload age, such as `4 years ago`, on a separate line. This is not a request for calendar dates.
- Put a small diamond bullet before each of those two lines. Treat the bullets as decorative, without duplicating them in accessible text.
- Insert a space between the numeric value and an abbreviated unit: `111 M views`, not `111M views`. Preserve localized wording, number formatting, and accessibility information.
- When moving right, keep the selected tile at the leading edge of the row. Earlier tiles remain reachable with Left but are offscreen. Use the reclaimed space to show the next two tiles when available.
- Preserve thumbnail size, selected-card details, title behaviour, focus zoom, previews, click/long-click, and other browse navigation.
- Give the black duration badge rounded corners.
- Give Shorts thumbnails visibly rounder corners without changing their portrait aspect ratio.

### Playback speed and counts

- Replace the speed selector's visible `Playback speed` heading with the existing `action_video_speed.png` speedometer symbol. Retain an accessible description.
- Offer `1x`, `1.2x`, `1.5x`, `1.7x`, `2x`, and `2.2x`, in that order.
- Preserve the existing Up shortcut: eligible active playback immediately changes to 1.5x and opens the selector with 1.5x focused. Adding 1x allows returning to normal speed.
- Hide the displayed dislike count. Preserve the dislike button and its action, and preserve likes and other metadata.
- Dismiss the main playback controls after one second without input, both during playback and while paused. Do not dismiss suggested-video rows or the speed selector with this timer.

### Subtitles

- White Google Sans Regular at a 21sp base size.
- Black background at 60% opacity.
- One vertically connected background box around all lines in a subtitle cue. Its width follows the widest line, with padding and rounded outer corners only. No gaps or doubled opacity where lines meet.
- Preserve native text layout, wrapping, alignment, timing, position controls, character fallback, and subtitle selection.
- Apply the new appearance to new defaults and to every existing profile once, when that profile is next loaded. Later explicit user customization must remain effective; do not overwrite preferences on every playback.
- Bundle the genuine Google Sans font and its SIL Open Font License. The official Google Fonts repository supplies the font; do not substitute Roboto.

## Constraints and non-goals

- Work in the existing Android Java/native Leanback and ExoPlayer architecture.
- Do not replace tiles with a WebView, introduce a new subtitle rendering framework, or add a runtime font download.
- Do not redesign the rail, branding, title placement, playback transport controls, recommendations, or subtitle language selection.
- The original controls default to three idle seconds while playing and remain open while paused. Replace that with the requested one-second behaviour, including existing saved settings on their next load. Later explicit timeout customization remains effective.
- Suggested-video rows remain open. The speed selector still has no dismissal timer. Do not dismiss dialogs or loading/seek interactions through the main-controls timer.
- Preserve unrelated dirty edits, including existing playback-speed-menu changes. Re-read current files before editing.
- Do not commit unrelated files, push, install an APK, launch an app, or navigate the shared TV without separate authorization. A design-only commit is part of the brainstorming workflow.

## Approaches considered

### 1. Correct the existing native data and presentation paths — selected

Fix metadata extraction/enrichment, reuse selected-avatar fetching, configure native row alignment, and modify the existing presenters, popup, preferences, and native subtitle painter. This preserves working focus and playback behaviour and keeps changes scoped.

The user selected this approach. It requires focused regressions for metadata variants, asynchronous/recycled tiles, row geometry, subtitle rendering, and saved-preference migration.

### 2. Replace tile and subtitle components — not selected

Custom replacement components offer more layout freedom but duplicate working behaviour and introduce unnecessary risk to focus, previews, text wrapping, accessibility, and maintenance. They are not needed for the requested changes.

## Proposed implementation boundaries

### Metadata and selected cards

Correct TV tile metadata interpretation in `MediaServiceCore` where structural information is available. Preserve the existing generic subtitle/metadata behaviour required by other consumers, or introduce narrowly scoped structured accessors if changing existing methods would affect them. Pass distinct channel, views, and upload-age values to browse presentation.

Handle both the two-line channel-plus-stats fixture and the combined metadata shape demonstrated by the broken tile. Use authoritative selected-video metadata when identity or statistics are absent, owning the request independently of playback. Reuse the existing batched avatar lookup after channel identity is known; never put a video thumbnail in the avatar slot.

Do not split arbitrary translated strings on spaces or treat the first bullet-separated segment as a channel without verifying its meaning. Missing/failed metadata should remain visibly unavailable, with repository-standard logging, rather than inventing a channel or count.

Bind the views and upload-age labels independently. Apply numeric/unit spacing only where it is a count abbreviation; do not rewrite titles, channel names, or unrelated translated text.

### Row alignment and rounding

Use the browse-only native horizontal-row alignment facilities, respecting focus zoom, the rail inset, RTL layout, beginning/end boundaries, and restored selection. Do not remove previous items from the adapter or intercept Left to skip them.

Use existing native clipping/background mechanisms for the duration badge and Shorts image wrapper. Keep badges and watched-progress indicators inside the thumbnail clip.

### Speed menu and dislike count

Modify `PlaybackSpeedMenu` in place, integrating rather than reverting existing navigation-sound changes. The icon replaces the heading visually; the six choices remain focusable, usable by remote, and accessible. The menu still closes on selection or dismissal.

Remove the dislike-count addition from playback display text, not dislike data retrieval or the thumbs-down action.

### Subtitle font, appearance, and migration

Use a static regular Google Sans asset compatible with the supported Android versions; the published font is variable, so verify conversion or obtain a genuine compatible static instance. Preserve the license and use native fallback for characters not covered by the font.

The common subtitle configuration and native painter should support the selected appearance without forcing rounded boxes onto unrelated styles. Use a single paint operation for the connected box behind the native text layout, not overlapping per-line opaque spans.

Provide a one-time preference migration for every existing profile when that profile is next loaded, preserving unrelated player preferences and allowing later user changes. Exact storage/version markers and safe integration with profile loading are left to the builder. The migration must not repeatedly restore the new style after a user changes it. Record completion per profile so loading one profile does not suppress migration of another.

## Builder decisions and remaining choices

- Proposed mock corner radii: subtitle box 10dp, duration badge approximately 4–5dp, Shorts approximately 14dp. Adjust only as needed to reproduce the approved visual intent and avoid clipping.
- Retain the current immediate 1.5x shortcut and dislike button. The user subsequently changed main-controls dismissal to one second, including while paused.
- On a final row with fewer than two upcoming items, show only available items. Never fabricate or duplicate tiles.
- Reuse shared helpers where they actually fit. The existing `RoundedBackgroundSpan` is a replacement span that does not implement a connected multiline rounded box; it is not an automatic solution.
- Exact metadata accessors, migration mechanics, font packaging location, and focused test selectors are implementation choices, subject to the invariants above.
- Saved-style migration scope is user-approved: every existing profile, when next loaded.

## Mock references

The browser companion contains the browse/speed mock and the final connected subtitle mock:

- `.superpowers\brainstorm\1220-1795548348\content\channel-layout-preview-v8.html`
- `.superpowers\brainstorm\1220-1795548348\content\subtitle-connected-21sp-v7.html`

The first uses captured TV artwork; some channel avatars and unavailable metadata are illustrative. The subtitle scene is an illustration, not an actual playback capture. Browser text sizing approximates TV sizing and requires physical-device confirmation.

## Validation and acceptance

- Add focused regressions that fail before the fix for missing channel rows, both metadata shapes, separated views/age, count-unit spacing, missing values, and stale asynchronous/recycled bindings.
- Exercise actual native horizontal-row navigation: selected tile leading, two upcoming tiles when available, previous tile offscreen but reachable, no overlap from focus zoom, stable row height, and correct end/RTL behaviour.
- Verify duration and Shorts rounding using the existing drawing/test facilities, including watched progress and portrait dimensions.
- Extend existing speed-menu tests for 1x and 2.2x selection, icon accessibility, initial 1.5x focus/application, and dismissal.
- Verify playback text omits dislike counts while preserving likes and the dislike action.
- Test subtitle font/style/size, one connected background for one/two/three lines, exact 60% alpha without overlap darkening, wrapping/positioning, and isolation from other styles.
- Test saved-style migration once, persistence, preserved unrelated preferences, and later customization.
- Run the smallest affected existing test suites, then the relevant release build and lint using the repository's existing Gradle setup. Run whitespace validation for touched files.
- No physical-TV success claim until the user authorizes deployment and the implemented result is visually checked on the TV.

## Approval status

The user approved the written native design, then explicitly requested one-second dismissal while paused and instructed implementation to proceed. Implementation is inline; upstream integration and deployment remain outside scope.
