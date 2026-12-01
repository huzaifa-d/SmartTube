package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other;

import android.app.Activity;
import android.media.SoundPool;
import android.provider.Settings;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.utils.NavigationSound;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSoundPool;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class PlaybackSpeedMenuTest {
    @Test
    public void normalAndTwoPointTwoSpeedsCanBeConfirmed() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout anchor = new FrameLayout(activity);
        activity.setContentView(anchor);
        PlaybackSpeedMenu picker = new PlaybackSpeedMenu();
        List<Float> applied = new ArrayList<>();
        picker.show(anchor, applied::add);
        PopupWindow window = ReflectionHelpers.getField(picker, "mWindow");
        LinearLayout menu = (LinearLayout) window.getContentView();
        assertTrue(menu.getChildAt(0) instanceof android.widget.ImageView);
        assertEquals(activity.getString(R.string.video_speed),
                menu.getChildAt(0).getContentDescription().toString());
        assertEquals("1x", ((TextView) menu.getChildAt(1)).getText().toString());
        assertEquals("2.2x", ((TextView) menu.getChildAt(6)).getText().toString());
        assertTrue(menu.getChildAt(3).hasFocus());
        menu.getChildAt(1).performClick();
        assertEquals(Arrays.asList(1.5f, 1f), applied);
        picker.show(anchor, applied::add);
        window = ReflectionHelpers.getField(picker, "mWindow");
        ((LinearLayout) window.getContentView()).getChildAt(6).performClick();
        assertEquals(Arrays.asList(1.5f, 1f, 1.5f, 2.2f), applied);
        assertFalse(window.isShowing());
    }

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
        assertTrue(menu.getChildAt(3).hasFocus());
        menu.getChildAt(4).requestFocus();
        assertEquals("Moving focus must not change playback before confirmation", 1, applied.size());
        assertEquals("1.7x", ((TextView) menu.getChildAt(4)).getText().toString());
        menu.getChildAt(4).performClick();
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
        menu.getChildAt(5).performClick();
        assertEquals(Arrays.asList(1.5f, 1.5f, 2f), applied);
        picker.dismiss();
    }

    @Test
    public void directionalKeysPlayTheClipAtPopupEdgesWithoutSelectingSpeed() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Settings.System.putInt(activity.getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, 1);
        ReflectionHelpers.setStaticField(NavigationSound.class, "sInstance", null);
        NavigationSound sound = NavigationSound.instance(activity);
        SoundPool pool = ReflectionHelpers.getField(sound, "mPool");
        ShadowSoundPool shadow = Shadows.shadowOf(pool);
        shadow.notifyResourceLoaded(R.raw.navigation, true);
        FrameLayout anchor = new FrameLayout(activity);
        activity.setContentView(anchor);
        PlaybackSpeedMenu picker = new PlaybackSpeedMenu();
        List<Float> applied = new ArrayList<>();
        picker.show(anchor, applied::add);
        try {
            PopupWindow window = ReflectionHelpers.getField(picker, "mWindow");
            LinearLayout menu = (LinearLayout) window.getContentView();
            menu.measure(android.view.View.MeasureSpec.makeMeasureSpec(320, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(500, android.view.View.MeasureSpec.EXACTLY));
            menu.layout(0, 0, 320, 500);
            for (int i = 0; i < 4; i++) {
                assertTrue(menu.dispatchKeyEvent(
                        new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)));
                assertTrue("Arrow feedback must not swallow popup focus movement",
                        menu.getChildAt(Math.min(4 + i, 6)).hasFocus());
            }
            assertEquals(4, shadow.getResourcePlaybacks(R.raw.navigation).size());
            assertEquals(Arrays.asList(1.5f), applied);
            assertTrue(window.isShowing());
        } finally {
            picker.dismiss();
            ReflectionHelpers.setStaticField(NavigationSound.class, "sInstance", null);
        }
    }
}
