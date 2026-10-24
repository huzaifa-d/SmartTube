package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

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
    public void youTogglesWithoutDispatchingAContentRequest() {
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

    @Test
    public void backCollapsesChildrenAndKeepsContentSelection() {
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
    public void rightReturnsToContentWithoutDroppingYouExpansion() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Button content = new Button(activity);
        BrowseNavigationModel model = new BrowseNavigationModel();
        BrowseNavigationLayout layout = new BrowseNavigationLayout(
                activity, content, model, item -> {});
        activity.setContentView(layout);
        layout.openNavigation();
        layout.findViewWithTag(YOU).performClick();
        layout.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertTrue(content.hasFocus());
        assertTrue(model.isYouExpanded());
        assertFalse(model.isRailFocused());
        assertEquals(View.GONE, layout.findViewWithTag(HISTORY).getVisibility());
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
        assertFalse(layout.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)));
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
