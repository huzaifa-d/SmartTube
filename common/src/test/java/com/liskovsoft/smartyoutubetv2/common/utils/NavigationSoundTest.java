package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.app.Dialog;
import android.media.SoundPool;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.common.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowSoundPool;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28}, shadows = NavigationSoundTest.TrackingSoundPool.class)
public class NavigationSoundTest {
    private Activity mActivity;
    private NavigationSound mSound;
    private TrackingSoundPool mPool;

    @Before
    public void setUp() {
        mActivity = Robolectric.buildActivity(Activity.class).setup().get();
        Settings.System.putInt(mActivity.getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, 1);
        mSound = new NavigationSound(mActivity);
        SoundPool pool = ReflectionHelpers.getField(mSound, "mPool");
        mPool = (TrackingSoundPool) Shadows.shadowOf(pool);
        mPool.notifyResourceLoaded(R.raw.navigation, true);
    }

    @After
    public void tearDown() {
        ReflectionHelpers.setStaticField(NavigationSound.class, "sInstance", null);
    }

    @Test
    public void everyDirectionalDownPlaysAtBlockedEdgesIncludingRepeats() {
        View root = new View(mActivity);
        int[] keys = {KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT};
        for (int key : keys) {
            assertTrue(mSound.dispatch(root, new KeyEvent(KeyEvent.ACTION_DOWN, key), event -> false));
        }
        assertTrue(mSound.dispatch(root,
                new KeyEvent(1, 2, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, 3),
                event -> false));
        assertEquals(5, mPool.getResourcePlaybacks(R.raw.navigation).size());
        assertEquals("Restart rather than stack half-second clips", 4, mPool.stops);
        for (ShadowSoundPool.Playback playback : mPool.getResourcePlaybacks(R.raw.navigation)) {
            assertEquals(0, playback.loop);
            assertEquals(1f, playback.rate, 0f);
        }
    }

    @Test
    public void keyUpsAndOtherKeysDelegateWithoutCustomFeedback() {
        View root = new View(mActivity);
        int[] keys = {KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BACK,
                KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE};
        int[] delegated = {0};
        for (int key : keys) {
            KeyEvent event = new KeyEvent(KeyEvent.ACTION_UP, key);
            assertFalse(mSound.dispatch(root, event, forwarded -> {
                assertSame(event, forwarded);
                assertTrue(root.isSoundEffectsEnabled());
                delegated[0]++;
                return false;
            }));
            if (key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_DPAD_DOWN
                    && key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) {
                assertTrue(mSound.dispatch(root, new KeyEvent(KeyEvent.ACTION_DOWN, key),
                        forwarded -> true));
            }
        }
        assertEquals(keys.length, delegated[0]);
        assertFalse(mPool.wasResourcePlayed(R.raw.navigation));
    }

    @Test
    public void disabledSoundEffectsKeepNavigationSilentWithoutChangingSetting() {
        Settings.System.putInt(mActivity.getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, 0);
        assertTrue(mSound.dispatch(new View(mActivity),
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN), event -> false));
        assertFalse(mPool.wasResourcePlayed(R.raw.navigation));
        assertEquals(0, Settings.System.getInt(mActivity.getContentResolver(),
                Settings.System.SOUND_EFFECTS_ENABLED, 1));
    }

    @Test
    public void unhandledNavigationMovesFocusAndHandledNavigationIsNotRepeated() {
        LinearLayout row = new LinearLayout(mActivity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button first = new Button(mActivity);
        Button second = new Button(mActivity);
        row.addView(first, new LinearLayout.LayoutParams(100, 100));
        row.addView(second, new LinearLayout.LayoutParams(100, 100));
        mActivity.setContentView(row);
        row.measure(View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY));
        row.layout(0, 0, 500, 200);
        assertTrue(first.requestFocus());
        assertTrue(mSound.dispatch(row,
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT), event -> false));
        assertTrue(second.hasFocus());
        assertTrue(mSound.dispatch(row,
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT), event -> true));
        assertTrue("Existing key handlers keep control of navigation", second.hasFocus());
    }

    @Test
    public void nativeSoundFlagsAreRestoredEvenWhenDispatchThrows() {
        LinearLayout root = new LinearLayout(mActivity);
        View enabled = new View(mActivity);
        View disabled = new View(mActivity);
        disabled.setSoundEffectsEnabled(false);
        root.addView(enabled);
        root.addView(disabled);
        try {
            mSound.dispatch(root, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP), event -> {
                assertFalse(root.isSoundEffectsEnabled());
                assertFalse(enabled.isSoundEffectsEnabled());
                assertFalse(disabled.isSoundEffectsEnabled());
                throw new IllegalStateException("test dispatch");
            });
            fail("Dispatch errors must not be hidden");
        } catch (IllegalStateException expected) {
            assertEquals("test dispatch", expected.getMessage());
        }
        assertTrue(root.isSoundEffectsEnabled());
        assertTrue(enabled.isSoundEffectsEnabled());
        assertFalse(disabled.isSoundEffectsEnabled());
    }

    @Test
    public void pendingOrFailedLoadsDoNotPlayOrQueueDelayedSounds() {
        NavigationSound pending = new NavigationSound(mActivity);
        SoundPool pool = ReflectionHelpers.getField(pending, "mPool");
        TrackingSoundPool shadow = (TrackingSoundPool) Shadows.shadowOf(pool);
        View root = new View(mActivity);
        pending.dispatch(root, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP),
                event -> false);
        shadow.notifyResourceLoaded(R.raw.navigation, false);
        pending.dispatch(root, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP),
                event -> false);
        assertFalse(shadow.wasResourcePlayed(R.raw.navigation));
        shadow.notifyResourceLoaded(R.raw.navigation, true);
        assertFalse(shadow.wasResourcePlayed(R.raw.navigation));
        pending.dispatch(root, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP),
                event -> false);
        assertTrue(shadow.wasResourcePlayed(R.raw.navigation));
    }

    @Test
    public void windowInstallationIsIdempotentAndCoversWindowDispatchedKeys() {
        NavigationSound.install(mActivity.getWindow());
        Object callback = mActivity.getWindow().getCallback();
        NavigationSound.install(mActivity.getWindow());
        assertSame(callback, mActivity.getWindow().getCallback());
        NavigationSound sound = NavigationSound.instance(mActivity);
        SoundPool pool = ReflectionHelpers.getField(sound, "mPool");
        TrackingSoundPool shadow = (TrackingSoundPool) Shadows.shadowOf(pool);
        shadow.notifyResourceLoaded(R.raw.navigation, true);
        assertTrue(mActivity.getWindow().getCallback().dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)));
        assertEquals(1, shadow.getResourcePlaybacks(R.raw.navigation).size());
    }

    @Test
    public void dialogWindowsUseTheSamePlayerAndNestedDispatchDoesNotDoublePlay() {
        Dialog dialog = new Dialog(mActivity);
        NavigationSound.install(dialog.getWindow());
        NavigationSound sound = NavigationSound.instance(mActivity);
        SoundPool pool = ReflectionHelpers.getField(sound, "mPool");
        TrackingSoundPool shadow = (TrackingSoundPool) Shadows.shadowOf(pool);
        shadow.notifyResourceLoaded(R.raw.navigation, true);
        dialog.show();
        try {
            assertTrue(dialog.getWindow().getCallback().dispatchKeyEvent(
                    new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)));
            View root = new View(mActivity);
            assertTrue(sound.dispatch(root,
                    new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN),
                    event -> sound.dispatch(root, event, forwarded -> true)));
            assertEquals(2, shadow.getResourcePlaybacks(R.raw.navigation).size());
        } finally {
            dialog.dismiss();
        }
    }

    @Test
    public void blockedFocusRetainsTheViewsUnhandledMoveBehavior() {
        int[] moves = {0};
        LinearLayout root = new LinearLayout(mActivity) {
            @Override
            public boolean dispatchUnhandledMove(View focused, int direction) {
                assertEquals(View.FOCUS_DOWN, direction);
                moves[0]++;
                return true;
            }
        };
        Button button = new Button(mActivity);
        root.addView(button);
        mActivity.setContentView(root);
        assertTrue(button.requestFocus());
        assertTrue(mSound.dispatch(root,
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN), event -> false));
        assertEquals(1, moves[0]);
    }

    @Test
    public void applicationLifecycleCoversActivitiesWithoutTheSharedBaseClass() {
        NavigationSound.install(mActivity.getApplication());
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        NavigationSound sound = NavigationSound.instance(activity);
        SoundPool pool = ReflectionHelpers.getField(sound, "mPool");
        TrackingSoundPool shadow = (TrackingSoundPool) Shadows.shadowOf(pool);
        shadow.notifyResourceLoaded(R.raw.navigation, true);
        assertTrue(activity.getWindow().getCallback().dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)));
        assertEquals(1, shadow.getResourcePlaybacks(R.raw.navigation).size());
    }

    @Implements(SoundPool.class)
    public static class TrackingSoundPool extends ShadowSoundPool {
        int stops;

        @Implementation
        protected void stop(int streamId) {
            stops++;
        }
    }
}
