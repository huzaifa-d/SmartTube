package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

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
    @Test
    public void selectedCardDoesNotAddAHeaderTitleOrReserveExtraBrowseSpace() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        FrameLayout rows = new FrameLayout(activity);
        rows.setId(R.id.browse_container_dock);
        rows.setPadding(3, 7, 11, 13);
        content.addView(rows, new FrameLayout.LayoutParams(-1, -1));
        Button card = new Button(activity);
        rows.addView(card);
        BrowseNavigationLayout layout = new BrowseNavigationLayout(activity, content,
                new BrowseNavigationModel(), item -> {});
        activity.setContentView(layout);
        Video video = new Video();
        video.title = "The full selected title\nincluding another line";
        card.setTag(R.id.browse_card_video, video);
        card.setSelected(true);
        int width = View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY);
        layout.measure(width, height);
        layout.layout(0, 0, 1000, 700);
        assertEquals("Only browse content and navigation should remain", 2, layout.getChildCount());
        assertEquals(7, rows.getPaddingTop());
        assertEquals(0, ((FrameLayout.LayoutParams) content.getLayoutParams()).getMarginEnd());
        layout.openNavigation();
        assertEquals(2, layout.getChildCount());
        card.setSelected(false);
        layout.measure(width, height);
        assertEquals(7, rows.getPaddingTop());
    }

    @Test
    public void referenceGlyphsAreCenteredWithOuterInsetAndInterRowSpacing() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new Button(activity), model, item -> {});
        activity.setContentView(layout);
        layout.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        layout.layout(0, 0, 1000, 800);
        ScrollView dock = (ScrollView) layout.getChildAt(1);
        assertTrue(dock.getLeft() > 0);
        LinearLayout home = layout.findViewWithTag(HOME);
        LinearLayout search = layout.findViewWithTag(SEARCH);
        View glyph = home.getChildAt(0);
        assertEquals(home.getWidth() / 2f, glyph.getLeft() + glyph.getWidth() / 2f, .51f);
        LinearLayout settings = layout.findViewWithTag(SETTINGS);
        View cog = settings.getChildAt(0);
        assertEquals(settings.getWidth() / 2f, cog.getLeft() + cog.getWidth() / 2f, .51f);
        assertEquals(settings.getHeight() / 2f, cog.getTop() + cog.getHeight() / 2f, .51f);
        assertTrue(home.getTop() > search.getBottom());
        assertEquals(0xff111111, ((BrowseIcon) ((android.widget.ImageView) glyph).getDrawable()).color());
        assertEquals(0xfff6f6f6, ((BrowseIcon) ((android.widget.ImageView)
                search.getChildAt(0)).getDrawable()).color());
        layout.openNavigation();
        assertEquals(View.VISIBLE, home.getChildAt(1).getVisibility());
        assertEquals(BrowseFonts.regular(activity), ((android.widget.TextView) home.getChildAt(1)).getTypeface());
        assertTrue(layout.findViewWithTag(SEARCH).isFocusable());
    }
    @Test
    public void roundedDockWrapsContentAndCanScrollExpandedChildrenOnShortScreens() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new Button(activity), new BrowseNavigationModel(), item -> {});
        activity.setContentView(layout);
        ScrollView dock = (ScrollView) layout.getChildAt(1);
        int width = View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY);
        int tall = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY);
        layout.measure(width, tall);
        layout.layout(0, 0, 1000, 800);
        assertTrue(dock.getHeight() < layout.getHeight());
        assertTrue(dock.getTop() > 0);
        assertNotNull(dock.getBackground());
        layout.openNavigation();
        int shortHeight = View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY);
        layout.measure(width, shortHeight);
        layout.layout(0, 0, 1000, 180);
        assertTrue(dock.getHeight() <= 180);
        assertTrue(dock.getChildAt(0).getHeight() > dock.getHeight());
        layout.findViewWithTag(SETTINGS).requestFocus();
        dock.fullScroll(View.FOCUS_DOWN);
        assertTrue(dock.getScrollY() > 0);
        assertEquals(View.VISIBLE, layout.findViewWithTag(PLAYLISTS).getVisibility());
    }

    @Test
    public void floatingDockRespectsRtlWithoutChangingTheStartInset() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Button content = new Button(activity);
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, content, new BrowseNavigationModel(), item -> {});
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        activity.setContentView(layout);
        layout.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY));
        layout.layout(0, 0, 1000, 600);
        assertEquals(1000 - Math.round(14 * activity.getResources().getDisplayMetrics().density),
                layout.getChildAt(1).getRight());
        assertEquals(Math.round(64 * activity.getResources().getDisplayMetrics().density),
                ((FrameLayout.LayoutParams) content.getLayoutParams()).getMarginStart());
    }

    @Test
    public void allSixRootsAreVisibleAndHistoryRoutesDirectly() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        BrowseNavigationModel model = new BrowseNavigationModel();
        List<BrowseNavigationModel.Item> opened = new ArrayList<>();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new FrameLayout(activity), model, opened::add);
        activity.setContentView(layout);
        layout.openNavigation();
        for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
            assertEquals(View.VISIBLE, layout.findViewWithTag(item).getVisibility());
        }
        layout.findViewWithTag(HISTORY).performClick();
        assertEquals(HISTORY, opened.get(0));
    }

    @Test
    public void closingRailPreservesHistorySelectionAndAllRoots() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new Button(activity), model, item -> {});
        activity.setContentView(layout);
        layout.openNavigation();
        model.select(HISTORY);
        layout.findViewWithTag(HISTORY).requestFocus();
        layout.closeNavigation();
        assertFalse(model.isRailFocused());
        assertEquals(View.VISIBLE, layout.findViewWithTag(HISTORY).getVisibility());
        assertEquals(HISTORY, model.selected());
    }

    @Test
    public void disablingNavigationDoesNotDispatchDestinations() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        List<BrowseNavigationModel.Item> opened = new ArrayList<>();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, new FrameLayout(activity), new BrowseNavigationModel(), opened::add);
        layout.setNavigationAvailable(false);
        layout.findViewWithTag(HOME).performClick();
        layout.openNavigation();
        assertTrue(opened.isEmpty());
        assertEquals(View.GONE, ((View) layout.findViewWithTag(HOME).getParent()).getVisibility());
    }

    @Test
    public void rightReturnsToContentWithoutHidingHistoryAndPlaylists() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Button content = new Button(activity);
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, content, model, item -> {});
        activity.setContentView(layout);
        layout.openNavigation();
        layout.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertTrue(content.hasFocus());
        assertFalse(model.isRailFocused());
        assertEquals(View.VISIBLE, layout.findViewWithTag(HISTORY).getVisibility());
        assertEquals(View.VISIBLE, layout.findViewWithTag(PLAYLISTS).getVisibility());
    }

    @Test
    public void leftMovesBetweenCardsBeforeEnteringRail() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        LinearLayout content = new LinearLayout(activity);
        Button first = new Button(activity);
        Button second = new Button(activity);
        content.addView(first, new LinearLayout.LayoutParams(150, 80));
        content.addView(second, new LinearLayout.LayoutParams(150, 80));
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, content, model, item -> {});
        activity.setContentView(layout);
        int size = View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY);
        layout.measure(size, size);
        layout.layout(0, 0, 1000, 1000);
        second.requestFocus();
        assertTrue(layout.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)));
        assertTrue(first.hasFocus());
        assertSame(first, FocusFinder.getInstance().findNextFocus(
                content, second, View.FOCUS_LEFT));
        assertFalse(model.isRailFocused());
        first.requestFocus();
        layout.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
        assertTrue(layout.findViewWithTag(HOME).hasFocus());
        assertTrue(model.isRailFocused());
    }

    @Test
    public void panelExpansionDoesNotChangeContentMargin() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Button content = new Button(activity);
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, content, new BrowseNavigationModel(), item -> {});
        activity.setContentView(layout);
        int margin = ((FrameLayout.LayoutParams) content.getLayoutParams()).getMarginStart();
        layout.openNavigation();
        assertEquals(margin,
                ((FrameLayout.LayoutParams) content.getLayoutParams()).getMarginStart());
        assertEquals(Math.round(64 * activity.getResources().getDisplayMetrics().density), margin);
    }
}
