package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other;

import android.app.Activity;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class PlaybackSpeedMenuTest {
    @Test
    public void openingAppliesOnePointFiveAndConfirmingAppliesAnotherSpeed() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout anchor = new FrameLayout(activity);
        activity.setContentView(anchor);
        PlaybackSpeedMenu picker = new PlaybackSpeedMenu();
        List<Float> applied = new ArrayList<>();
        picker.show(anchor, applied::add);
        PopupWindow window = ReflectionHelpers.getField(picker, "mWindow");
        LinearLayout menu = (LinearLayout) window.getContentView();
        assertTrue(window.isShowing());
        assertEquals(Arrays.asList(1.5f), applied);
        assertTrue(menu.getChildAt(2).hasFocus());
        menu.getChildAt(3).requestFocus();
        assertEquals("Moving focus must not change playback before confirmation", 1, applied.size());
        assertEquals("1.7x", ((TextView) menu.getChildAt(3)).getText().toString());
        menu.getChildAt(3).performClick();
        assertEquals(Arrays.asList(1.5f, 1.7f), applied);
        assertFalse(window.isShowing());
    }

    @Test
    public void backDismissesWithoutChangingSpeedAndReopeningResetsToOnePointFive() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout anchor = new FrameLayout(activity);
        activity.setContentView(anchor);
        PlaybackSpeedMenu picker = new PlaybackSpeedMenu();
        List<Float> applied = new ArrayList<>();
        picker.show(anchor, applied::add);
        PopupWindow window = ReflectionHelpers.getField(picker, "mWindow");
        window.getContentView().dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
        window.getContentView().dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
        assertFalse(window.isShowing());
        assertEquals(Arrays.asList(1.5f), applied);
        picker.show(anchor, applied::add);
        window = ReflectionHelpers.getField(picker, "mWindow");
        LinearLayout menu = (LinearLayout) window.getContentView();
        menu.getChildAt(4).performClick();
        assertEquals(Arrays.asList(1.5f, 1.5f, 2f), applied);
        picker.dismiss();
    }
}
