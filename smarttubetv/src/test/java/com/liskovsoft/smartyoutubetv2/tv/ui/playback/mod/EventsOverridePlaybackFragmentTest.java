package com.liskovsoft.smartyoutubetv2.tv.ui.playback.mod;

import android.view.KeyEvent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class EventsOverridePlaybackFragmentTest {
    private static class Fragment extends EventsOverridePlaybackFragment {
        boolean visible;
        boolean available = true;
        int shortcuts;
        int tickles;

        @Override public boolean isControlsOverlayVisible() {
            return visible;
        }

        @Override public void tickle() {
            tickles++;
        }

        @Override protected boolean onPlaybackSpeedShortcut() {
            shortcuts++;
            return available;
        }
    }

    @Test
    public void hiddenControlsConsumeShortcutAndRepeatWithoutReopeningControls() {
        Fragment fragment = new Fragment();
        assertTrue(fragment.onInterceptInputEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)));
        assertTrue(fragment.onInterceptInputEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN,
                KeyEvent.KEYCODE_DPAD_UP, 1)));
        assertTrue(fragment.onInterceptInputEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP)));
        assertEquals(1, fragment.shortcuts);
        assertEquals(0, fragment.tickles);
        assertTrue(fragment.onInterceptInputEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)));
        assertEquals(2, fragment.shortcuts);
    }

    @Test
    public void visibleControlsAndUnavailablePlaybackRetainNormalUpNavigation() {
        Fragment fragment = new Fragment();
        fragment.visible = true;
        assertFalse(fragment.onInterceptInputEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)));
        assertEquals(0, fragment.shortcuts);
        assertEquals(1, fragment.tickles);
        fragment.visible = false;
        fragment.available = false;
        assertFalse(fragment.onInterceptInputEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)));
        assertEquals(1, fragment.shortcuts);
        assertEquals(2, fragment.tickles);
    }
}
