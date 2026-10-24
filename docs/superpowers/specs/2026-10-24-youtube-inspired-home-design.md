# YouTube-inspired home screen

Date: 2026-10-24

Status: Design sections approved; written specification awaiting user review.

## Goal and scope

Make SmartTube's home/browse screen feel closer to the official YouTube TV
interface, addressing the condensed font and crowded sidebar first. This is a
targeted refresh, not a pixel-identical clone or replacement of the browsing
framework.

The broader request includes search and the video player. Those are separate
future design phases. Phase one changes home/browse typography, video cards and
sidebar navigation only. Search and Settings remain accessible through their
existing screens. Search results and player controls are not restyled.

## Chosen approach

Use existing Android TV browsing components, content destinations, feed loading
and playback. Add the new sidebar presentation and scoped visual changes.

Alternatives considered:

- Settings-only cleanup: smallest change, but does not meet the font and grouped
  navigation requirements.
- Full home-screen rewrite: greater visual freedom, but substantially more work
  and risk to remote navigation.

## Visual design

- Dark charcoal background.
- Normal-width Android system sans-serif typography, not a proprietary YouTube
  font. Use a compact, medium-weight treatment for titles and smaller, muted
  metadata.
- Video titles use up to two lines; longer titles truncate without overlapping
  metadata.
- Rounded 16:9 thumbnails and a clearly visible remote-focus outline.
- Preserve current card density and UI scale preferences.
- Preserve existing recommendation data and row order. Do not introduce a new
  recommendation system or category chips.

Desktop previews communicate direction only. Final font rendering, spacing and
focus visibility must be checked on the TV.

## Sidebar structure

Top-level destinations, in order:

1. Search
2. Home
3. Subscriptions
4. You
5. Settings

When You is expanded, its indented children appear immediately below it, in order:

1. History
2. Playlists
3. Watch later

You is a grouping control, not a new library content screen. Its children use
existing content destinations. Other sections and custom pinned entries are
hidden from this presentation, but their stored preferences and data are not
deleted. Settings must remain reachable.

The sidebar shows compact icons while focus is on videos and expands to labels
when focus enters it. You starts collapsed on a fresh browse session. Keep its
expansion and selection stable during ordinary navigation within that session.
Do not add a new cross-restart expansion preference in this phase.

## Remote navigation

Focus means the item currently selected by the TV remote.

- Left enters navigation from the first content column; existing movement
  between other content columns remains unchanged.
- Right from a destination returns focus to its content.
- OK on You expands or collapses its children. OK on a child opens that
  destination using the existing content-loading path.
- Back while navigation is focused first collapses an expanded You group;
  subsequent Back uses the existing navigation behaviour.
- Navigation never leaves focus on a hidden child. Collapsing the group while a
  child is focused moves navigation focus to You.
- Remember the selected destination during ordinary navigation. If a destination
  becomes unavailable, select Home visibly rather than showing a blank surface.

## Architecture and data flow

The existing SidebarService owns stored section and pinned-item preferences.
BrowsePresenter and the TV browse/header components already connect destinations
to their content. Reuse those responsibilities rather than adding another feed
or account layer.

Derive the five-item sidebar and You children as a presentation over existing
destinations. Keep grouping/expansion state separate from stored section data,
and keep actual content loading on existing paths.

The home/browse view applies the new typography and card appearance. Shared
resources must not inadvertently change search results or player
recommendations. The implementation plan must trace the active themed card
layouts before choosing edits: lb_video_card_view.xml explicitly notes that its
text views are replaced by themed layouts at runtime.

Relevant existing components include:

- common: SidebarService, BrowsePresenter, MainUISettingsPresenter,
  GeneralSettingsPresenter and existing preferences.
- smarttubetv: BrowseFragment, SectionHeaderItem, IconHeaderItemPresenter and
  the existing header/browse support fragments.
- Existing video-card layouts and styles, including their runtime themed
  replacements.

Native nested sidebar expansion may require a small extension to the existing
header renderer. Resolve the exact implementation and affected files in the
implementation plan; do not replace the browsing framework.

## Errors, accounts and empty content

Reuse existing loading indicators, error messages and sign-in prompts. Empty
History, playlists and Watch later destinations show the existing empty-state
behaviour without crashing or trapping focus.

Account switching refreshes destination content through existing account
handling. It must not delete hidden pins or stored preferences, leave stale
content selected or make Settings inaccessible.

No changes to login, authentication, networking, certificate handling, playback
behaviour or recommendation logic are included.

## Validation

Add focused tests for sidebar ordering, grouping, expansion/collapse, destination
mapping, selection fallback and preservation of stored hidden entries. Include
the case of collapsing You while a child has focus.

Build the stable release and run stable-release lint using the installed
ARM-native Java 17. Check that styling changes do not leak into search or player
recommendations.

On the Sony TV, verify:

- Compact and expanded sidebar states and all five top-level entries.
- You children and the Left, Right, OK and Back behaviours.
- Signed-out prompts, empty destinations and account switching.
- Long titles, readable metadata, focus visibility and existing UI scale.
- Video launching and unchanged search/player screens.

Sign the resulting APK with the existing local signing key and install it as a
data-preserving update. Never uninstall an app or clear its data to force the
update. Verify installation and inspect the UI on the TV before claiming the
refresh works.

## Exclusions and delivery boundaries

Do not add unrelated refactoring, new UI frameworks, downloaded proprietary
fonts, new feeds, new account functionality or new persistent customisation
settings. Preserve existing branding edits.

This document approves a design direction, not a claim of an exact official
YouTube interface or a security certification. Implementation planning begins
only after the user reviews and approves this written specification.
