# YouTube-Inspired Home Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refresh the home/browse typography, cards and sidebar while preserving feeds, playback, account controls and stored user data.

**Architecture:** Keep Leanback's PageRow adapter and fragment factory as the content router. Hide its visual headers and wrap its root with a small browse-only navigation view; Search and You are actions rather than fake content pages. Add mandatory content destinations to the presenter's in-memory section list without altering SidebarService preferences, and scope card styling through a VideoCardPresenter subclass.

**Tech Stack:** Existing Java 8 Android sources, Android Views, locally modified Leanback, RxJava 2, JUnit 4, Robolectric, Gradle 7.5, ARM64 Java 17 and existing Android SDK.

---

## Approved scope and execution rules

Source specification:
`docs\superpowers\specs\2026-10-24-youtube-inspired-home-design.md`
(design commit `7b0a76bf2`).

Execution is **inline**, as requested by the user's standing preference. Do not
dispatch subagents or ask the execution-mode question again. This plan does not
authorise a push. Re-read the current version of each file before editing; the
working tree already contains user-approved branding changes that must not be
overwritten or accidentally committed.

Search, Home, Subscriptions, You and Settings are the only top-level navigation
entries. You expands to History, Playlists and Watch later. Other pins remain in
storage, not in the visible navigation. Search and playback interfaces stay
unchanged. Keep the existing local signing key and never uninstall an app or
clear its data to force installation.

### Local execution notes

The Windows ARM64 build needs the ignored local init script
`build\local-tools\arm-java.init.gradle`. Append
`-I .\build\local-tools\arm-java.init.gradle` to the Gradle commands below.
It selects the cached Windows x64 protoc executable because protoc 3.17.3 has
no Windows ARM64 artifact. Gradle and compilation still use ARM64 Java 17;
only legacy Robolectric tests fork the existing Java 11 runtime because their
ASM version cannot instrument Java 17 classes. No dependency versions changed.

Implementation keeps routing assertions in a separate
`BrowseNavigationRoutingTest` so the state-model tests remain pure JUnit.
Card focus outlines use a foreground drawable rather than a background stroke,
which the thumbnail could cover. The Sony reports only `armeabi-v7a`/`armeabi`,
so deploy the smaller ARM32 APK while retaining the signed universal build.
On-device testing also exposed that this Leanback fork bypasses PageRow routing
under `HEADERS_DISABLED`. Use `HEADERS_HIDDEN` and hide `browse_headers_dock`
instead; a framework-level routing regression test covers this distinction.

## Findings that constrain the implementation

- `BrowseFragment`'s adapter is also Leanback's content router. Removing hidden
  sections from that adapter without changing the presenter breaks positional
  selection. Keep the adapter; hide only its headers.
- `BrowseSectionFragmentFactory.createFragment()` creates a content fragment for
  every PageRow. Do not add Search or You as fake PageRows.
- Existing `BrowseFragment.indexOf()` returns zero for missing IDs. Replace that
  with an explicit missing result and validate every affected caller.
- `BrowsePresenter.initPinnedData()` calls `initPasswordSection()` last. Preserve
  that order: adding mandatory sections after it could expose locked content.
- Account changes reconstruct section mappings. Install the compact destinations
  on every reconstruction, not only on initial launch.
- `SidebarService` persists the user's pins/order. Do not call `enableSection()`
  or `pinItem()` merely to construct the new visual sidebar.
- Watch later uses browse channel ID `VLWL` in
  `MediaServiceCore\youtubeapi\src\main\java\com\liskovsoft\youtubeapi\browse\v2\BrowseApiHelper.kt`.
  The existing ContentService accepts a MediaItem for a channel-as-grid request.
  Add a local section route through that API, not a new endpoint or service.
- `lb_video_card_view.xml` is not the final text layout. The active themed title
  and content layouts are inflated at runtime. Style the created browse card,
  not the shared XML.
- Search and player recommendations use `VideoCardPresenter` too. Leave its
  default behaviour unchanged and use a subclass only under BrowseFragment.
- Existing normal cards are 200dp by 110dp. Keep calculated width and UI scaling,
  but derive browse image height as width times 9/16.

## File map

All new Java files use the package corresponding to their directory. Do not add
dependencies or replace the browsing framework.

| File | Responsibility |
| --- | --- |
| `common\src\main\java\com\liskovsoft\smartyoutubetv2\common\app\models\data\BrowseSection.java` | Reserve app-local Watch later section ID |
| `common\src\main\java\com\liskovsoft\smartyoutubetv2\common\app\presenters\BrowsePresenter.java` | Ensure in-memory destinations; reuse authenticated loading |
| `common\src\main\res\values\browse_navigation.xml` (new) | You and Watch later labels |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationModel.java` (new) | Pure ordering, expansion, focus and selected-destination state |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationLayout.java` (new) | Compact rail, expanded labels, remote-key boundary handling |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseFragment.java` | Connect navigation actions to existing PageRows |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\VideoCardPresenter.java` | Minimal protected colour-update hook |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenter.java` (new) | Browse-only type, card dimensions, rounded image and focus treatment |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\video\MultipleRowsFragment.java` | Choose scoped card presenter for browse rows |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\video\VideoGridFragment.java` | Choose scoped card presenter for browse grids |
| `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\video\MultiVideoGridFragment.java` | Choose scoped presenter for browse multi-grid video cards |
| `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationModelTest.java` (new) | Pure model regression tests |
| `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationLayoutTest.java` (new) | Remote and visual-state tests |
| `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenterTest.java` (new) | Scoped typography/layout tests |
| `common\src\test\java\com\liskovsoft\smartyoutubetv2\common\app\presenters\CompactBrowseSectionsTest.java` (new) | In-memory sections and preference preservation |

## Build environment

Run these assignments in every PowerShell invocation that runs Gradle or signing
tools; shell environment does not persist between calls.

```powershell
$env:JAVA_HOME = 'A:\CopilotScratch\SmartTube\build\local-tools\microsoft-jdk-17-arm64\jdk-17.0.20.1+1'
$env:ANDROID_HOME = 'A:\Android\SDK'
$env:GRADLE_USER_HOME = 'A:\CopilotScratch\SmartTube\build\gradle-user-home'
```

The ignored Gradle user-home properties already point the daemon at that ARM64
JDK. Do not change system-wide Java. Use existing dependencies; if an offline
test fails specifically because a required artifact is missing, rerun that
validation online rather than modifying manifests or disabling checks.

Every implementation commit must contain:

```text
Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
Copilot-Session: 657b1c95-589f-402c-8dce-b4b5d38cd51c
```

Stage only each task's files, never `git add .`.

### Task 1: Test and implement the navigation model

**Create:** `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationModel.java`

**Test:** `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationModelTest.java`

- [ ] **Step 1: Write the failing tests.**

```java
package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;
import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel.Item.*;

public class BrowseNavigationModelTest {
    @Test public void collapsedOrderHasOnlyFiveEntries() {
        assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, YOU, SETTINGS),
                new BrowseNavigationModel().visibleItems());
    }

    @Test public void youExpandsInPlaceAndDoesNotSelectContent() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.select(HOME);
        model.toggleYou();
        assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, YOU,
                HISTORY, PLAYLISTS, WATCH_LATER, SETTINGS), model.visibleItems());
        assertEquals(HOME, model.selected());
    }

    @Test public void collapsingChildMovesFocusToYouButPreservesContent() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.toggleYou();
        model.select(HISTORY);
        model.focus(HISTORY);
        model.toggleYou();
        assertEquals(YOU, model.focused());
        assertEquals(HISTORY, model.selected());
        assertFalse(model.isYouExpanded());
    }

    @Test public void compactRailHidesChildrenWithoutLosingExpansion() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.toggleYou();
        model.setRailFocused(false);
        assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, YOU, SETTINGS),
                model.railItems());
        assertTrue(model.isYouExpanded());
        model.setRailFocused(true);
        assertEquals(8, model.railItems().size());
    }

    @Test public void unavailableDestinationFallsBackToHome() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.select(HISTORY);
        model.reconcile(Arrays.asList(HOME, SUBSCRIPTIONS, SETTINGS));
        assertEquals(HOME, model.selected());
        assertEquals(HOME, model.focused());
    }

    @Test public void actionEntriesCannotBecomeContentDestinations() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.select(HOME);
        model.select(SEARCH);
        model.select(YOU);
        assertEquals(HOME, model.selected());
    }

    @Test public void firstVisitIsCollapsedAndHomeSelected() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        assertFalse(model.isYouExpanded());
        assertEquals(HOME, model.selected());
    }
}
```

- [ ] **Step 2: Run the test and confirm failure from the missing class.**

```powershell
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigationModelTest' --offline --no-daemon --console=plain
```

- [ ] **Step 3: Add the complete model.**

```java
package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class BrowseNavigationModel {
    public enum Item {
        SEARCH, HOME, SUBSCRIPTIONS, YOU, HISTORY, PLAYLISTS, WATCH_LATER, SETTINGS;

        public boolean isChild() {
            return this == HISTORY || this == PLAYLISTS || this == WATCH_LATER;
        }

        public boolean isDestination() {
            return this != SEARCH && this != YOU;
        }
    }

    private static final List<Item> ROOTS = Collections.unmodifiableList(
            Arrays.asList(Item.SEARCH, Item.HOME, Item.SUBSCRIPTIONS, Item.YOU,
                    Item.SETTINGS));
    private static final List<Item> EXPANDED = Collections.unmodifiableList(
            Arrays.asList(Item.SEARCH, Item.HOME, Item.SUBSCRIPTIONS, Item.YOU,
                    Item.HISTORY, Item.PLAYLISTS, Item.WATCH_LATER, Item.SETTINGS));
    private boolean mYouExpanded;
    private boolean mRailFocused;
    private Item mSelected = Item.HOME;
    private Item mFocused = Item.HOME;

    public List<Item> visibleItems() {
        return mYouExpanded ? EXPANDED : ROOTS;
    }

    public List<Item> railItems() {
        return mRailFocused ? visibleItems() : ROOTS;
    }

    public void toggleYou() {
        mYouExpanded = !mYouExpanded;
        if (!mYouExpanded && mFocused.isChild()) {
            mFocused = Item.YOU;
        }
    }

    public boolean isYouExpanded() { return mYouExpanded; }
    public void setRailFocused(boolean focused) { mRailFocused = focused; }
    public boolean isRailFocused() { return mRailFocused; }
    public Item selected() { return mSelected; }
    public Item focused() { return mFocused; }

    public void focus(Item item) {
        mFocused = item.isChild() && !mYouExpanded ? Item.YOU : item;
    }

    public void select(Item item) {
        if (item.isDestination()) {
            mSelected = item;
        }
    }

    public void reconcile(List<Item> available) {
        if (!available.contains(mSelected)) {
            mSelected = Item.HOME;
            mFocused = Item.HOME;
        }
    }
}
```

- [ ] **Step 4: Rerun the command from step 2.** Expect seven passing tests.
- [ ] **Step 5: Commit only the model and its test**, using message
  `feat: model compact browse navigation` and the required trailers.

### Task 2: Supply content destinations without rewriting preferences

**Modify:** `common\src\main\java\com\liskovsoft\smartyoutubetv2\common\app\models\data\BrowseSection.java`

**Modify:** `common\src\main\java\com\liskovsoft\smartyoutubetv2\common\app\presenters\BrowsePresenter.java`

**Create:** `common\src\main\res\values\browse_navigation.xml`

**Test:** `common\src\test\java\com\liskovsoft\smartyoutubetv2\common\app\presenters\CompactBrowseSectionsTest.java`

- [ ] **Step 1: Write the failing test.** This uses the repository's existing
  Robolectric approach and private-field helper; it does not subscribe to feeds
  or contact Google.

```java
package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.content.Context;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class CompactBrowseSectionsTest {
    @Test public void mandatorySectionsDoNotOverwriteStoredPins() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        SidebarService sidebar = SidebarService.instance(context);
        List<Object> before = new ArrayList<>(sidebar.getPinnedItems());
        BrowsePresenter.unhold();
        BrowsePresenter presenter = BrowsePresenter.instance(context);
        Method init = BrowsePresenter.class.getDeclaredMethod("initPinnedSections");
        init.setAccessible(true);
        init.invoke(presenter);
        Object value = Helpers.getField(presenter, "mSections");
        assertTrue(value instanceof List);
        List<?> sections = (List<?>) value;
        for (int id : new int[] { MediaGroup.TYPE_HOME,
                MediaGroup.TYPE_SUBSCRIPTIONS, MediaGroup.TYPE_HISTORY,
                MediaGroup.TYPE_USER_PLAYLISTS, MediaGroup.TYPE_SETTINGS,
                BrowseSection.ID_WATCH_LATER }) {
            int count = 0;
            for (Object object : sections) {
                if (((BrowseSection) object).getId() == id) { count++; }
            }
            assertEquals("section " + id, 1, count);
        }
        for (Object object : sections) {
            BrowseSection section = (BrowseSection) object;
            if (section.getId() == BrowseSection.ID_WATCH_LATER) {
                assertTrue(section.isAuthOnly());
            }
        }
        assertEquals(before, new ArrayList<>(sidebar.getPinnedItems()));
        int size = sections.size();
        init.invoke(presenter);
        assertEquals(size, ((List<?>) Helpers.getField(presenter, "mSections")).size());
        assertEquals(before, new ArrayList<>(sidebar.getPinnedItems()));
        BrowsePresenter.unhold();
    }

    @Test public void watchLaterIdDoesNotCollideWithCoreDestinations() {
        assertEquals(23, BrowseSection.ID_WATCH_LATER);
        assertNotEquals(MediaGroup.TYPE_BLOCKED_CHANNELS, BrowseSection.ID_WATCH_LATER);
    }
}
```

- [ ] **Step 2: Run and confirm missing-constant failure.**

```powershell
.\gradlew.bat :common:testStstableReleaseUnitTest --tests '*CompactBrowseSectionsTest' --offline --no-daemon --console=plain
```

- [ ] **Step 3: Reserve the next app-local section ID** in BrowseSection, below
  the existing type constants. Core MediaGroup currently ends at ID 22; do not
  edit that submodule.

```java
public static final int ID_WATCH_LATER = 23;
```

- [ ] **Step 4: Add default-language labels** in the new common resource file.
  Existing common lint already allows untranslated labels; do not copy English
  strings into other locales.

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="browse_you">You</string>
    <string name="browse_watch_later">Watch later</string>
</resources>
```

- [ ] **Step 5: Update the presenter's mappings and section construction.**
  Import `SimpleMediaItem` from the existing data package. Replace the
  conditional Settings mapping at the end of `initSectionMapping()` with:

```java
mSectionsMapping.put(MediaGroup.TYPE_SETTINGS, new BrowseSection(
        MediaGroup.TYPE_SETTINGS, getContext().getString(R.string.header_settings),
        BrowseSection.TYPE_SETTINGS_GRID, R.drawable.icon_settings));
mSectionsMapping.put(BrowseSection.ID_WATCH_LATER, new BrowseSection(
        BrowseSection.ID_WATCH_LATER,
        getContext().getString(R.string.browse_watch_later),
        BrowseSection.TYPE_GRID, R.drawable.icon_history, true));
```

  Settings is now always a destination, but the existing password-section gate
  still runs after section construction. Do not change its authentication checks.

  At the end of `initRowAndGridMapping()` add the existing-service mapping:

```java
Video watchLater = new Video();
watchLater.channelId = "VLWL";
mGridMapping.put(BrowseSection.ID_WATCH_LATER,
        getContentService().getGroupObserve(SimpleMediaItem.from(watchLater)));
```

  At the end of `initPinnedSections()`, after its existing loop, add:

```java
for (int id : new int[] { MediaGroup.TYPE_HOME, MediaGroup.TYPE_SUBSCRIPTIONS,
        MediaGroup.TYPE_HISTORY, MediaGroup.TYPE_USER_PLAYLISTS,
        BrowseSection.ID_WATCH_LATER, MediaGroup.TYPE_SETTINGS }) {
    BrowseSection required = mSectionsMapping.get(id);
    if (required == null) {
        throw new IllegalStateException("Missing compact browse section: " + id);
    }
    if (!mSections.contains(required)) {
        mSections.add(required);
    }
}
```

  Add the read-only query used by the view:

```java
public boolean isCompactNavigationAvailable() {
    return AccountsData.instance(getContext()).isPasswordAccepted();
}
```

  Leave `initPinnedData()`'s ordering unchanged:
  `initPinnedSections()`, `initPinnedCallbacks()`, `initPasswordSection()`.
  Leave authCheck(), account listeners, request disposal, pagination and
  error handling unchanged.

- [ ] **Step 6: Rerun the targeted common tests.** Expect both tests to pass and
  verify by diff that SidebarService was not modified.
- [ ] **Step 7: Commit only this task's four files**, using message
  `feat: expose compact browse destinations without changing pins`.

### Task 3: Build the browse-only navigation surface

**Create:** `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationLayout.java`

**Test:** `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseNavigationLayoutTest.java`

Use a wrapping FrameLayout instead of changing the Leanback library. Keep its
content margin at 64dp. An expanded 224dp navigation panel overlays that content,
so navigating the sidebar does not recalculate video columns or change density.
All eight row views are created once; toggling visibility must not destroy the
currently focused view.

- [ ] **Step 1: Write failing view tests.**

```java
package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;
import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel.Item.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class BrowseNavigationLayoutTest {
    @Test public void youTogglesWithoutDispatchingAContentRequest() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        BrowseNavigationModel model = new BrowseNavigationModel();
        List<BrowseNavigationModel.Item> opened = new ArrayList<>();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new FrameLayout(activity), model, opened::add);
        activity.setContentView(layout);
        layout.openNavigation();
        layout.findViewWithTag(YOU).performClick();
        assertTrue(model.isYouExpanded());
        assertEquals(View.VISIBLE, layout.findViewWithTag(HISTORY).getVisibility());
        assertTrue(opened.isEmpty());
        layout.findViewWithTag(HISTORY).performClick();
        assertEquals(HISTORY, opened.get(0));
    }

    @Test public void backCollapsesChildrenAndKeepsContentSelection() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new FrameLayout(activity), model, item -> {});
        activity.setContentView(layout);
        layout.openNavigation();
        layout.findViewWithTag(YOU).performClick();
        model.select(HISTORY);
        layout.findViewWithTag(HISTORY).requestFocus();
        assertTrue(layout.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)));
        assertTrue(layout.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)));
        assertFalse(model.isYouExpanded());
        assertTrue(layout.findViewWithTag(YOU).hasFocus());
        assertEquals(HISTORY, model.selected());
    }

    @Test public void disablingNavigationDoesNotDispatchDestinations() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        List<BrowseNavigationModel.Item> opened = new ArrayList<>();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new FrameLayout(activity),
                new BrowseNavigationModel(), opened::add);
        layout.setNavigationAvailable(false);
        layout.findViewWithTag(HOME).performClick();
        assertTrue(opened.isEmpty());
        assertEquals(View.GONE, layout.findViewWithTag(HOME).getParent() instanceof View
                ? ((View) layout.findViewWithTag(HOME).getParent()).getVisibility() : -1);
    }

    @Test public void rightReturnsToContentWithoutDroppingYouExpansion() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Button content = new Button(activity);
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, content, model, item -> {});
        activity.setContentView(layout);
        layout.openNavigation();
        layout.findViewWithTag(YOU).performClick();
        layout.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertTrue(content.hasFocus());
        assertTrue(model.isYouExpanded());
        assertFalse(model.isRailFocused());
        assertEquals(View.GONE, layout.findViewWithTag(HISTORY).getVisibility());
    }
}
```

- [ ] **Step 2: Run and confirm the missing-view failure.**

```powershell
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigationLayoutTest' --offline --no-daemon --console=plain
```

- [ ] **Step 3: Add the complete navigation view.**

```java
package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import java.util.EnumMap;
import java.util.Map;

public final class BrowseNavigationLayout extends FrameLayout {
    public interface Listener {
        void onOpen(BrowseNavigationModel.Item item);
    }

    private final BrowseNavigationModel mModel;
    private final Listener mListener;
    private final View mContent;
    private final LinearLayout mRail;
    private final Map<BrowseNavigationModel.Item, LinearLayout> mRows =
            new EnumMap<>(BrowseNavigationModel.Item.class);
    private boolean mAvailable = true;
    private boolean mConsumeBackUp;

    public BrowseNavigationLayout(Context context, View content,
            BrowseNavigationModel model, Listener listener) {
        super(context);
        mContent = content;
        mModel = model;
        mListener = listener;
        setBackgroundColor(Color.rgb(15, 15, 15));
        content.setBackgroundColor(Color.rgb(15, 15, 15));
        setClipChildren(false);
        LayoutParams contentParams = new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        contentParams.setMarginStart(dp(64));
        addView(content, contentParams);
        mRail = new LinearLayout(context);
        mRail.setOrientation(LinearLayout.VERTICAL);
        mRail.setPadding(dp(8), dp(24), dp(8), dp(16));
        mRail.setBackgroundColor(Color.rgb(15, 15, 15));
        if (Build.VERSION.SDK_INT >= 21) {
            mRail.setElevation(dp(8));
        }
        LayoutParams railParams = new LayoutParams(dp(64),
                LayoutParams.MATCH_PARENT, Gravity.START);
        addView(mRail, railParams);
        for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
            addRow(item);
        }
        refresh();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int label(BrowseNavigationModel.Item item) {
        switch (item) {
            case SEARCH: return R.string.settings_search;
            case HOME: return R.string.header_home;
            case SUBSCRIPTIONS: return R.string.header_subscriptions;
            case YOU: return R.string.browse_you;
            case HISTORY: return R.string.header_history;
            case PLAYLISTS: return R.string.header_playlists;
            case WATCH_LATER: return R.string.browse_watch_later;
            case SETTINGS: return R.string.header_settings;
            default: throw new IllegalArgumentException("Unknown navigation item: " + item);
        }
    }

    private int icon(BrowseNavigationModel.Item item) {
        switch (item) {
            case SEARCH: return R.drawable.action_search;
            case HOME: return R.drawable.icon_home;
            case SUBSCRIPTIONS: return R.drawable.icon_subscriptions;
            case YOU: return R.drawable.browse_title_account;
            case HISTORY:
            case WATCH_LATER: return R.drawable.icon_history;
            case PLAYLISTS: return R.drawable.icon_playlist;
            case SETTINGS: return R.drawable.icon_settings;
            default: throw new IllegalArgumentException("Unknown navigation item: " + item);
        }
    }

    private void addRow(BrowseNavigationModel.Item item) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setTag(item);
        row.setContentDescription(getContext().getString(label(item)));
        row.setPadding(dp(item.isChild() ? 20 : 8), 0, dp(8), 0);
        ImageView image = new ImageView(getContext());
        image.setImageResource(icon(item));
        image.setColorFilter(Color.WHITE);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(image, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView text = new TextView(getContext());
        text.setText(label(item));
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextSize(15);
        text.setTextColor(Color.WHITE);
        text.setSingleLine(true);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        textParams.setMarginStart(dp(12));
        row.addView(text, textParams);
        mRows.put(item, row);
        row.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                mModel.setRailFocused(true);
                mModel.focus(item);
                refresh();
            }
        });
        row.setOnClickListener(view -> {
            if (!mAvailable) { return; }
            if (item == BrowseNavigationModel.Item.YOU) {
                mModel.toggleYou();
                refresh();
                mRows.get(mModel.focused()).requestFocus();
            } else {
                mListener.onOpen(item);
            }
        });
        mRail.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    }

    public void refresh() {
        LayoutParams railParams = (LayoutParams) mRail.getLayoutParams();
        railParams.width = dp(mModel.isRailFocused() ? 224 : 64);
        mRail.setLayoutParams(railParams);
        for (Map.Entry<BrowseNavigationModel.Item, LinearLayout> entry : mRows.entrySet()) {
            BrowseNavigationModel.Item item = entry.getKey();
            LinearLayout row = entry.getValue();
            row.setVisibility(mModel.railItems().contains(item) ? VISIBLE : GONE);
            row.getChildAt(1).setVisibility(mModel.isRailFocused() ? VISIBLE : GONE);
            boolean selected = item == mModel.selected()
                    || (item == BrowseNavigationModel.Item.YOU
                    && mModel.selected().isChild() && !mModel.isRailFocused());
            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(dp(24));
            background.setColor(row.hasFocus() ? Color.rgb(65, 65, 65)
                    : selected ? Color.rgb(40, 40, 40) : Color.TRANSPARENT);
            row.setBackground(background);
            row.setSelected(selected);
        }
    }

    public void openNavigation() {
        if (!mAvailable) { return; }
        mModel.setRailFocused(true);
        mModel.focus(mModel.selected());
        refresh();
        mRows.get(mModel.focused()).requestFocus();
    }

    public void closeNavigation() {
        View main = mContent.findViewById(R.id.scale_frame);
        if ((main != null ? main : mContent).requestFocus()) {
            mModel.setRailFocused(false);
            refresh();
        }
    }

    public void setNavigationAvailable(boolean available) {
        mAvailable = available;
        mRail.setVisibility(available ? VISIBLE : GONE);
        LayoutParams params = (LayoutParams) mContent.getLayoutParams();
        params.setMarginStart(available ? dp(64) : 0);
        mContent.setLayoutParams(params);
        if (!available) {
            mModel.setRailFocused(false);
        }
        refresh();
    }

    private boolean isInside(View view, View ancestor) {
        while (view != null) {
            if (view == ancestor) { return true; }
            view = view.getParent() instanceof View ? (View) view.getParent() : null;
        }
        return false;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.KEYCODE_BACK && mConsumeBackUp) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                mConsumeBackUp = false;
            }
            return true;
        }
        if (!mAvailable || event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }
        View focused = findFocus();
        if (isInside(focused, mRail)) {
            if (key == KeyEvent.KEYCODE_BACK && mModel.isYouExpanded()) {
                if (event.getRepeatCount() == 0) {
                    mModel.toggleYou();
                    refresh();
                    mRows.get(mModel.focused()).requestFocus();
                }
                mConsumeBackUp = true;
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                closeNavigation();
                return true;
            }
        } else if (key == KeyEvent.KEYCODE_DPAD_LEFT && focused != null
                && mContent instanceof ViewGroup) {
            View main = mContent.findViewById(R.id.scale_frame);
            ViewGroup boundary = main instanceof ViewGroup
                    ? (ViewGroup) main : (ViewGroup) mContent;
            if (!isInside(focused, boundary)) {
                return super.dispatchKeyEvent(event);
            }
            View next = FocusFinder.getInstance().findNextFocus(
                    boundary, focused, View.FOCUS_LEFT);
            if (next == null || next == focused) {
                openNavigation();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
```

- [ ] **Step 4: Run the view tests and model tests together.**

```powershell
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigationModelTest' --tests '*BrowseNavigationLayoutTest' --offline --no-daemon --console=plain
```

  Expect eleven passing tests. Test the focused view's child relationships after
  expansion, not a reconstructed copy. If the existing theme changes button
  focus in Robolectric, set `R.style.App_Theme_Leanback_Browse` on the test Activity
  before constructing the layout; do not weaken the focus assertions.

- [ ] **Step 5: Commit only the navigation layout and its test**, using message
  `feat: add compact browse rail with expandable library`.

### Task 4: Connect navigation to existing content routing

**Modify:** `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\ui\browse\BrowseFragment.java`

This task deliberately leaves SectionHeaderItem, the fragment factory,
IconHeaderItemPresenter, ExtendedHeadersSupportFragment and the Leanback library
unchanged. Existing headers remain an internal routing mechanism.

- [ ] **Step 1: Add destination mapping tests** to BrowseNavigationModelTest after
  adding imports for MediaGroup and BrowseSection. First add a separate
  package-private static mapping method to BrowseFragment only in step 3.

```java
@Test public void destinationIdsMatchExistingContentRoutes() {
    assertEquals(MediaGroup.TYPE_HOME, BrowseFragment.destinationId(HOME));
    assertEquals(MediaGroup.TYPE_SUBSCRIPTIONS, BrowseFragment.destinationId(SUBSCRIPTIONS));
    assertEquals(MediaGroup.TYPE_HISTORY, BrowseFragment.destinationId(HISTORY));
    assertEquals(MediaGroup.TYPE_USER_PLAYLISTS, BrowseFragment.destinationId(PLAYLISTS));
    assertEquals(BrowseSection.ID_WATCH_LATER, BrowseFragment.destinationId(WATCH_LATER));
    assertEquals(MediaGroup.TYPE_SETTINGS, BrowseFragment.destinationId(SETTINGS));
}
```

  Because referencing an Android Fragment class requires Android runtime support,
  annotate this test class with `@RunWith(RobolectricTestRunner.class)` and
  `@Config(sdk = 28, manifest = Config.NONE)`, importing these types and
  `org.junit.runner.RunWith`. This uses existing test dependencies.

- [ ] **Step 2: Run the model test selector.** Expect the missing-method failure.

- [ ] **Step 3: Add BrowseFragment integration code.**

  Add `MediaGroup` and repository `Log` imports. Add fields:

```java
private final BrowseNavigationModel mNavigationModel = new BrowseNavigationModel();
private BrowseNavigationLayout mNavigationLayout;
```

  In setupUi(), replace its two header-state calls with:

```java
setHeadersState(HEADERS_HIDDEN);
setHeadersTransitionOnBackEnabled(false);
```

  Replace onCreateView() with:

```java
@Override
public View onCreateView(LayoutInflater inflater, ViewGroup container,
        Bundle savedInstanceState) {
    View root = super.onCreateView(inflater, container, savedInstanceState);
    root.findViewById(R.id.browse_headers_dock).setVisibility(View.GONE);
    mNavigationLayout = new BrowseNavigationLayout(
            requireContext(), root, mNavigationModel, this::openNavigationItem);
    mProgressBarManager.setRootView(mNavigationLayout);
    return mNavigationLayout;
}
```

  Add these methods:

```java
static int destinationId(BrowseNavigationModel.Item item) {
    switch (item) {
        case HOME: return MediaGroup.TYPE_HOME;
        case SUBSCRIPTIONS: return MediaGroup.TYPE_SUBSCRIPTIONS;
        case HISTORY: return MediaGroup.TYPE_HISTORY;
        case PLAYLISTS: return MediaGroup.TYPE_USER_PLAYLISTS;
        case WATCH_LATER: return BrowseSection.ID_WATCH_LATER;
        case SETTINGS: return MediaGroup.TYPE_SETTINGS;
        default: throw new IllegalArgumentException("Not a content destination: " + item);
    }
}

private BrowseNavigationModel.Item navigationItem(int id) {
    for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
        if (item.isDestination() && destinationId(item) == id) {
            return item;
        }
    }
    return null;
}

private void openNavigationItem(BrowseNavigationModel.Item item) {
    if (!mBrowsePresenter.isCompactNavigationAvailable()) {
        refreshNavigation();
        return;
    }
    if (item == BrowseNavigationModel.Item.SEARCH) {
        SearchPresenter.instance(getContext()).startSearch(null);
        return;
    }
    int position = indexOf(destinationId(item));
    if (position == -1) {
        Log.e(TAG, "Unavailable browse destination: %s", item);
        position = indexOf(MediaGroup.TYPE_HOME);
        item = BrowseNavigationModel.Item.HOME;
    }
    if (position == -1) {
        Log.e(TAG, "Home destination unavailable during browse refresh");
        return;
    }
    mNavigationModel.select(item);
    mNavigationLayout.refresh();
    selectSection(position, true);
}

private void refreshNavigation() {
    if (mNavigationLayout == null) { return; }
    mNavigationLayout.setNavigationAvailable(
            mBrowsePresenter.isCompactNavigationAvailable());
    java.util.List<BrowseNavigationModel.Item> available = new java.util.ArrayList<>();
    for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
        if (item.isDestination() && indexOf(destinationId(item)) != -1) {
            available.add(item);
        }
    }
    mNavigationModel.reconcile(available);
    mNavigationLayout.refresh();
}
```

  Replace indexOf()'s last `return 0;` with `return -1;`. Existing header click
  listener must return before passing -1 into setSelectedPosition:

```java
if (newPosition == -1) {
    Log.e(TAG, "Clicked header no longer exists: %s", headerId);
    return;
}
```

  Add `refreshNavigation();` at the end of addSection(), removeSection() and
  removeAllSections(). These synchronous mutations are followed by the existing
  presenter selectSection() call; do not issue new content requests while a
  refresh is still rebuilding the adapter.

  Replace selectSection() with the explicit positional-to-ID guard:

```java
@Override
public void selectSection(int index, boolean focusOnContent) {
    if (mSectionRowAdapter.size() == 0) { return; }
    if (index < 0 || index >= mSectionRowAdapter.size()) {
        Log.e(TAG, "Invalid browse index: %s", index);
        index = indexOf(MediaGroup.TYPE_HOME);
        if (index == -1) { index = 0; }
    }
    PageRow row = (PageRow) mSectionRowAdapter.get(index);
    SectionHeaderItem header = (SectionHeaderItem) row.getHeaderItem();
    BrowseNavigationModel.Item item = navigationItem((int) header.getId());
    if (item == null && header.getType() != BrowseSection.TYPE_ERROR) {
        int homeIndex = indexOf(MediaGroup.TYPE_HOME);
        if (homeIndex == -1) {
            Log.e(TAG, "Cannot select hidden destination without Home");
            return;
        }
        index = homeIndex;
        item = BrowseNavigationModel.Item.HOME;
    }
    if (item != null) {
        mNavigationModel.select(item);
    }
    refreshNavigation();
    mFocusOnContent = focusOnContent;
    if (getSelectedPosition() == index) {
        focusOnContentIfNeeded();
        mBrowsePresenter.onSectionFocused(getSelectedHeaderId());
    }
    setSelectedPosition(index, false);
}
```

  That index-zero fallback is only for the existing error-only/locked adapter,
  when no Home PageRow exists. Do not substitute a content section into a locked
  adapter.

  Change focusOnContent() to close the compact rail rather than starting the
  disabled header transition:

```java
@Override
public void focusOnContent() {
    if (mNavigationLayout != null) {
        mNavigationLayout.closeNavigation();
    }
    if (getMainFragment() != null && getMainFragment().getView() != null) {
        getMainFragment().getView().requestFocus();
    }
}
```

  Before `super.onDestroyView()`, detach the layout reference:

```java
mNavigationLayout = null;
```

  Leave factory callbacks, current-fragment replacement, error pages and account
  listeners unchanged. Never load content directly from the navigation widget.

- [ ] **Step 4: Run both TV navigation test classes and the common section test
  in one Gradle invocation.**

```powershell
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigationModelTest' --tests '*BrowseNavigationLayoutTest' :common:testStstableReleaseUnitTest --tests '*CompactBrowseSectionsTest' --offline --no-daemon --console=plain
```

  Expect twelve TV tests and two common tests to pass.

- [ ] **Step 5: Commit BrowseFragment and its updated test**, using message
  `feat: connect compact rail to existing browse pages`.

### Task 5: Style only browse cards

**Modify:** `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\VideoCardPresenter.java`

**Create:** `smarttubetv\src\main\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenter.java`

**Modify:** the three browse/video fragment files listed in the file map.

**Test:** `smarttubetv\src\test\java\com\liskovsoft\smartyoutubetv2\tv\presenter\BrowseVideoCardPresenterTest.java`

- [ ] **Step 1: Write failing browse-card tests.**

```java
package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class BrowseVideoCardPresenterTest {
    private Activity activity() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        activity.setTheme(R.style.App_Theme_Leanback_Browse);
        return activity;
    }

    @Test public void browseCardUsesTwoNormalWidthTitleLines() {
        Activity activity = activity();
        View card = new BrowseVideoCardPresenter().onCreateViewHolder(
                new FrameLayout(activity)).view;
        TextView title = card.findViewById(R.id.title_text);
        TextView subtitle = card.findViewById(R.id.content_text);
        assertEquals(2, title.getMaxLines());
        assertEquals(1, subtitle.getMaxLines());
        assertEquals(Typeface.create("sans-serif-medium", Typeface.NORMAL),
                title.getTypeface());
        assertEquals(Typeface.create("sans-serif", Typeface.NORMAL),
                subtitle.getTypeface());
        assertNotEquals(title.getCurrentTextColor(), subtitle.getCurrentTextColor());
        card.setSelected(true);
        assertNotEquals(title.getCurrentTextColor(), subtitle.getCurrentTextColor());
    }

    @Test public void defaultPresenterKeepsItsOwnAppearance() {
        Activity activity = activity();
        View defaultCard = new VideoCardPresenter().onCreateViewHolder(
                new FrameLayout(activity)).view;
        View browseCard = new BrowseVideoCardPresenter().onCreateViewHolder(
                new FrameLayout(activity)).view;
        TextView defaultTitle = defaultCard.findViewById(R.id.title_text);
        TextView browseTitle = browseCard.findViewById(R.id.title_text);
        assertNotEquals(defaultTitle.getTypeface(), browseTitle.getTypeface());
    }
}
```

- [ ] **Step 2: Run and confirm the missing-subclass failure.**

```powershell
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseVideoCardPresenterTest' --offline --no-daemon --console=plain
```

- [ ] **Step 3: Change only the visibility of the existing colour hook** in
  VideoCardPresenter:

```java
protected void updateCardBackgroundColor(ComplexImageCardView view, boolean selected) {
```

  Keep its body and all default constructors/call sites unchanged.

- [ ] **Step 4: Add the complete browse subclass.**

```java
package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.RelativeLayout;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

public final class BrowseVideoCardPresenter extends VideoCardPresenter {
    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    @Override public ViewHolder onCreateViewHolder(ViewGroup parent) {
        ViewHolder holder = super.onCreateViewHolder(parent);
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        TextView title = card.findViewById(R.id.title_text);
        TextView content = card.findViewById(R.id.content_text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextSize(16);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setSingleLine(false);
        title.setLines(2);
        content.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        content.setTextSize(12);
        content.setEllipsize(TextUtils.TruncateAt.END);
        content.setSingleLine(true);
        View info = card.findViewById(R.id.info_field);
        info.setPadding(dp(card, 4), dp(card, 8), dp(card, 4), dp(card, 6));
        ViewGroup.LayoutParams infoParams = info.getLayoutParams();
        infoParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        info.setLayoutParams(infoParams);
        RelativeLayout.LayoutParams titleParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        title.setLayoutParams(titleParams);
        RelativeLayout.LayoutParams contentParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        contentParams.addRule(RelativeLayout.BELOW, R.id.title_text);
        contentParams.topMargin = dp(card, 4);
        content.setLayoutParams(contentParams);
        if (Build.VERSION.SDK_INT >= 21) {
            roundImage(card.findViewById(R.id.main_image_wrapper));
        }
        updateCardBackgroundColor(card, false);
        return holder;
    }

    @android.annotation.TargetApi(21)
    private void roundImage(View image) {
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(view, 8));
            }
        });
        image.setClipToOutline(true);
    }

    @Override protected void updateCardBackgroundColor(
            ComplexImageCardView view, boolean selected) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(15, 15, 15));
        background.setCornerRadius(dp(view, 8));
        background.setStroke(dp(view, 2), selected ? Color.WHITE : Color.TRANSPARENT);
        view.setBackground(background);
        View info = view.findViewById(R.id.info_field);
        if (info != null) { info.setBackgroundColor(Color.TRANSPARENT); }
        TextView title = view.findViewById(R.id.title_text);
        if (title != null) { title.setTextColor(Color.rgb(241, 241, 241)); }
        TextView content = view.findViewById(R.id.content_text);
        if (content != null) { content.setTextColor(Color.rgb(170, 170, 170)); }
    }

    @Override protected boolean isCardMultilineTitleEnabled(Context context) {
        return true;
    }

    @Override protected boolean isCardMultilineSubtitleEnabled(Context context) {
        return false;
    }

    @Override protected boolean isCardTextAutoScrollEnabled(Context context) {
        return false;
    }

    @Override protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        Pair<Integer, Integer> size = super.getCardDimensPx(context);
        return new Pair<>(size.first, Math.round(size.first * 9f / 16f));
    }
}
```

  API 17 retains rectangular thumbnails rather than calling unsupported
  outline APIs. The target Sony runs Android 12 and receives rounded thumbnails.
  Do not add a rendering library for older devices.

- [ ] **Step 5: Scope presenter construction to BrowseFragment ancestors.**
  Add `BrowseVideoCardPresenter` and `BrowseFragment` imports to each changed
  fragment. In MultipleRowsFragment, replace its normal presenter assignment:

```java
mCardPresenter = getParentFragment() instanceof BrowseFragment
        ? new BrowseVideoCardPresenter() : new VideoCardPresenter();
```

  In VideoGridFragment replace its presenter assignment:

```java
mCardPresenter = isShorts() ? new ShortsCardPresenter()
        : getParentFragment() instanceof BrowseFragment
        ? new BrowseVideoCardPresenter() : new VideoCardPresenter();
```

  In MultiVideoGridFragment replace only the second presenter assignment:

```java
mCardPresenter2 = getParentFragment() instanceof BrowseFragment
        ? new BrowseVideoCardPresenter() : new VideoCardPresenter();
```

  Do not modify ShortsCardPresenter, channel cards, settings cards,
  SearchTagsFragment, PlaybackFragment or shared title/content XML.

- [ ] **Step 6: Run all three TV test selectors together.**

```powershell
.\gradlew.bat :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigationModelTest' --tests '*BrowseNavigationLayoutTest' --tests '*BrowseVideoCardPresenterTest' --offline --no-daemon --console=plain
```

  Expect all tests to pass on the specified SDKs. Check parent-fragment
  scoping on the real TV; do not switch to a global default if a nested browse
  fragment needs an explicit constructor hook.

- [ ] **Step 7: Commit only the five implementation files and card test**, using
  message `feat: refresh browse card typography and focus styling`.

### Task 6: Validate integration, sign and verify the TV experience

**No new dependencies.** This task verifies the result rather than merely that
the code compiles.

- [ ] **Step 1: Check scope and whitespace.**

```powershell
git --no-pager diff --check
git --no-pager status --short
git --no-pager diff 7b0a76bf2 --name-only
```

  Confirm that existing branding changes were preserved. Search/player source,
  auth implementation, dependency manifests and submodule commits must not
  change. New documentation/test files and the exact mapped UI files are
  expected.

- [ ] **Step 2: Run the smallest complete test/build/lint set.**

```powershell
.\gradlew.bat :common:testStstableReleaseUnitTest --tests '*CompactBrowseSectionsTest' :smarttubetv:testStstableReleaseUnitTest --tests '*BrowseNavigationModelTest' --tests '*BrowseNavigationLayoutTest' --tests '*BrowseVideoCardPresenterTest' :smarttubetv:assembleStstableRelease :smarttubetv:lintStstableRelease --offline --no-daemon --console=plain
```

  Expect `BUILD SUCCESSFUL`, zero failing targeted tests and zero Error/Fatal
  lint issues. Report pre-existing warnings accurately; do not disable lint.
  Documentation-only plan creation does not require running this build.

- [ ] **Step 3: Sign a new output without overwriting the previous signed APK.**

```powershell
$unsigned = 'A:\CopilotScratch\SmartTube\smarttubetv\build\outputs\apk\ststable\release\SmartTube_stable_32.67_universal.apk'
$signed = 'A:\CopilotScratch\SmartTube\build\local-release\YouTube_32.67_home-refresh-signed.apk'
if (Test-Path -LiteralPath $signed) { throw 'Destination already exists; choose a new build filename' }
& 'A:\Android\SDK\build-tools\35.0.0\zipalign.exe' -c 4 $unsigned
if ($LASTEXITCODE -ne 0) { throw 'APK alignment verification failed' }
& 'A:\Android\SDK\build-tools\35.0.0\apksigner.bat' sign `
  --ks "$env:LOCALAPPDATA\SmartTubeLocalBuild\smarttube-local.p12" `
  --ks-key-alias smarttube-local `
  --ks-pass "file:$env:LOCALAPPDATA\SmartTubeLocalBuild\keystore-password.txt" `
  --out $signed $unsigned
if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
& 'A:\Android\SDK\build-tools\35.0.0\apksigner.bat' verify --verbose --print-certs $signed
if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed' }
Get-FileHash -LiteralPath $signed -Algorithm SHA256
```

  The certificate must match the installed local identity:
  `d0c0c748272cf19b518ac19a8d1f384a47a1db5163c0d081c1b8b11180c66752`.
  Never print the keystore password or include signing material in git.

- [ ] **Step 4: Connect and transfer with progress; do not repeat a live upload.**

```powershell
adb connect 10.0.0.72:5555
adb devices -l
adb -s 10.0.0.72:5555 push $signed /data/local/tmp/YouTube_home-refresh.apk
if ($LASTEXITCODE -ne 0) { throw 'TV APK upload failed' }
adb -s 10.0.0.72:5555 shell sha256sum /data/local/tmp/YouTube_home-refresh.apk
```

  Compare the full remote hash against the local SHA256 before installing.
  This TV's previous transfer was unusually slow. While it runs, inspect remote
  bytes in a separate command instead of starting a second upload:

```powershell
adb -s 10.0.0.72:5555 shell stat -c %s /data/local/tmp/YouTube_home-refresh.apk
```

  Divide received bytes by the local file length for percentage. An interrupted
  transfer must not be installed. If resuming is necessary, verify the saved
  prefix first and use `adb exec-in sh -c "cat >> remote_path"` with
  `Process.StandardInput.BaseStream` for raw binary bytes. Do not use
  PowerShell text pipelines or `adb shell` stdin for an APK.

- [ ] **Step 5: Install, verify and launch without erasing data.**

```powershell
adb -s 10.0.0.72:5555 shell pm install -r /data/local/tmp/YouTube_home-refresh.apk
if ($LASTEXITCODE -ne 0) { throw 'TV installation failed; do not uninstall automatically' }
adb -s 10.0.0.72:5555 shell dumpsys package org.smarttube.stable
adb -s 10.0.0.72:5555 shell am start -n org.smarttube.stable/com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity
```

  Expect `Success`, installed=true and versionName=32.67. A successful install is
  not evidence that the UI is correct.

- [ ] **Step 6: Verify these acceptance cases on the TV.**

| Case | Expected result |
| --- | --- |
| Home launch | Compact five-item rail, charcoal surface, normal-width card type |
| Left at first video column | Rail gains focus and labels expand |
| Left between video columns | Focus moves between cards; rail does not steal it |
| You + OK | Three indented children appear; no blank content page |
| Each You child + OK | Correct existing content opens, including Watch later |
| Right from rail | Content focus returns; child visibility collapses with rail |
| Back while You expanded | Children collapse; focused child moves to You |
| Back again | Existing browse/back behaviour, not a double Back event |
| Hidden boot destination | Home is visibly selected, not a hidden Music/Shorts page |
| Reopen/return from player | Destination remains selected; playback remains unchanged |
| Locked account | Original password page remains; compact rail cannot expose content |
| Signed out | Existing sign-in prompts/local History behaviour |
| Empty History/playlists | Visible empty/error state; Settings remains reachable |
| Account switch | No stale previous-account content or orphaned child focus |
| Long title | Two lines, ellipsis, no overlap with metadata |
| UI/video scale settings | Existing card density controls continue to work |
| Search results | Original card/font appearance retained |
| Player recommendations | Original card/font appearance retained |
| Settings entry | Existing settings screen reachable |

  Use user feedback for visual checks if the agent cannot see the TV. Ask before
  signing into another account, changing account data or taking screenshots
  containing personalised content. Do not claim signed-in account-switch tests
  passed if they were not performed.

- [ ] **Step 7: Remove only the uploaded temporary APK after installation.**

```powershell
adb -s 10.0.0.72:5555 shell rm /data/local/tmp/YouTube_home-refresh.apk
```

  Keep the signed local APK. Report actual test results, any unverified TV cases,
  the final APK path and whether deployment succeeded. No push without fresh
  explicit confirmation.

## Plan self-review checklist

- [x] Every phase-one specification requirement maps to a task or TV acceptance
  case; later search/player phases are explicitly excluded.
- [x] No pending placeholders, missing method bodies or undefined planned types.
- [x] Model enum names match layout, fragment mapping and tests.
- [x] Section ID 23 does not collide with existing core section IDs.
- [x] New destinations are constructed before the unchanged password gate.
- [x] Default card styling is unchanged; new styling is browse-scoped.
- [x] Every Android API added above minimum API 17 is guarded.
- [x] Selection stays ID-based at the custom rail boundary and positional only
  inside the original adapter/presenter contract.
- [x] No stored pins are removed, no passwords are printed, no app is uninstalled
  and no live upload is duplicated.
- [x] Test/build success is distinguished from real TV verification.
