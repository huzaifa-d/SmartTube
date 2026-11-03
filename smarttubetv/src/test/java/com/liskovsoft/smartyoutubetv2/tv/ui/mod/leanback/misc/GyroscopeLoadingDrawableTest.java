package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.Duration;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class GyroscopeLoadingDrawableTest {
    @Test
    public void hidingStopsAnimationAndCancelsScheduledFrame() {
        GyroscopeLoadingDrawable drawable = new GyroscopeLoadingDrawable(1);
        int[] calls = new int[2];
        drawable.setCallback(new Drawable.Callback() {
            @Override public void invalidateDrawable(Drawable who) {}
            @Override public void scheduleDrawable(Drawable who, Runnable what, long when) { calls[0]++; }
            @Override public void unscheduleDrawable(Drawable who, Runnable what) { calls[1]++; }
        });
        drawable.start();
        assertTrue(drawable.isRunning());
        assertEquals(1, calls[0]);
        drawable.setVisible(false, false);
        assertFalse(drawable.isRunning());
        assertEquals(1, calls[1]);
        drawable.run();
        assertEquals(1, calls[0]);
        drawable.setVisible(true, true);
        assertTrue(drawable.isRunning());
        assertEquals(2, calls[0]);
        drawable.stop();
    }

    @Test
    public void progressManagerKeepsDelayAndRemovesCustomAnimationOnHide() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        ProgressBarManager manager = new ProgressBarManager();
        manager.setRootView(root);
        manager.show();
        assertEquals(0, root.getChildCount());
        org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idleFor(Duration.ofMillis(500));
        assertEquals(1, root.getChildCount());
        Drawable animation = ((ProgressBar) root.getChildAt(0)).getIndeterminateDrawable();
        assertTrue(animation instanceof GyroscopeLoadingDrawable);
        root.draw(new android.graphics.Canvas());
        manager.hide();
        org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idleFor(Duration.ofMillis(50));
        assertEquals(0, root.getChildCount());
        assertFalse(((GyroscopeLoadingDrawable) animation).isRunning());
    }

    @Test
    public void projectedOrbitsKeepBothColorsAndAnimateTheirOffsetsWithCallerAlphaAndFilter() {
        GyroscopeLoadingDrawable drawable = new GyroscopeLoadingDrawable(1);
        drawable.setBounds(10, 20, 90, 100);
        drawable.setAlpha(120);
        android.graphics.ColorFilter filter = new android.graphics.PorterDuffColorFilter(
                android.graphics.Color.BLUE, android.graphics.PorterDuff.Mode.SRC_ATOP);
        drawable.setColorFilter(filter);
        java.util.List<Float> positions = new java.util.ArrayList<>();
        java.util.List<Integer> colors = new java.util.ArrayList<>();
        android.graphics.Canvas canvas = new android.graphics.Canvas() {
            @Override public void drawCircle(float x, float y, float radius, android.graphics.Paint paint) {
                positions.add(x);
                positions.add(y);
                colors.add(paint.getColor() & 0xffffff);
                assertEquals(120, paint.getAlpha());
                assertSame(filter, paint.getColorFilter());
                assertTrue(radius + Math.abs(x) <= 40);
                assertTrue(radius + Math.abs(y) <= 40);
            }
        };
        drawable.start();
        drawable.draw(canvas);
        assertEquals(java.util.Arrays.asList(0xff0000, 0xffffff), colors);
        java.util.List<Float> first = new java.util.ArrayList<>(positions);
        positions.clear();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(Duration.ofMillis(250));
        drawable.draw(canvas);
        assertNotEquals(first, positions);
        drawable.stop();
    }
}
