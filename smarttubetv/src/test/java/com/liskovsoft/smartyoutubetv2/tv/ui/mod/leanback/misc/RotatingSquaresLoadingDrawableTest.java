package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class RotatingSquaresLoadingDrawableTest {
    @Test
    public void hidingStopsAnimationAndCancelsScheduledFrame() {
        RotatingSquaresLoadingDrawable drawable = new RotatingSquaresLoadingDrawable(1);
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
        assertTrue(animation instanceof RotatingSquaresLoadingDrawable);
        root.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 800, 600);
        assertTrue(root.getChildAt(0).getWidth() >= animation.getIntrinsicWidth());
        assertTrue(root.getChildAt(0).getHeight() >= animation.getIntrinsicHeight());
        root.draw(new android.graphics.Canvas());
        manager.hide();
        org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idleFor(Duration.ofMillis(50));
        assertEquals(0, root.getChildCount());
        assertFalse(((RotatingSquaresLoadingDrawable) animation).isRunning());
    }

    @Test
    public void squaresUseInsideStrokesAndPreserveCallerAlphaAndFilter() {
        RotatingSquaresLoadingDrawable drawable = new RotatingSquaresLoadingDrawable(1);
        drawable.setBounds(10, 20, 10 + drawable.getIntrinsicWidth(),
                20 + drawable.getIntrinsicHeight());
        drawable.setAlpha(120);
        ColorFilter filter = new PorterDuffColorFilter(Color.BLUE, PorterDuff.Mode.SRC_ATOP);
        drawable.setColorFilter(filter);
        RecordingCanvas canvas = new RecordingCanvas();
        drawable.start();
        drawable.draw(canvas);
        assertEquals(2, canvas.squares.size());
        assertEquals(0xffffff, canvas.squares.get(0).paint.getColor() & 0xffffff);
        assertEquals(0xff3d00, canvas.squares.get(1).paint.getColor() & 0xffffff);
        for (Square square : canvas.squares) {
            assertEquals(Paint.Style.STROKE, square.paint.getStyle());
            assertEquals(2, square.paint.getStrokeWidth(), .001f);
            assertEquals(-23, square.left, .001f);
            assertEquals(-23, square.top, .001f);
            assertEquals(23, square.right, .001f);
            assertEquals(23, square.bottom, .001f);
            assertEquals(120, square.paint.getAlpha());
            assertSame(filter, square.paint.getColorFilter());
        }
        assertEquals(drawable.getBounds().exactCenterX(), canvas.centerX, .001f);
        assertEquals(drawable.getBounds().exactCenterY(), canvas.centerY, .001f);
        drawable.stop();
    }

    @Test
    public void oppositeSquaresAlternateEverySevenSeconds() {
        long[] times = {0, 1750, 3500, 5250, 7000, 8750, 10500, 12250, 14000, 15750};
        float[] angles = {0, 90, 180, 270, 360, 270, 180, 90, 0, 90};
        for (int i = 0; i < times.length; i++) {
            assertAngles(times[i], angles[i], .01f);
        }
    }

    @Test
    // Robolectric 4.6.1's API17 PathMeasure samples every curve as a straight line.
    @Config(sdk = 28)
    public void cssEaseInOutIsAppliedToEachQuarterTurnInBothDirections() {
        assertAngles(350, 7.35f, .15f);
        assertAngles(875, 45, .15f);
        assertAngles(2100, 97.35f, .15f);
        assertAngles(7350, 352.65f, .15f);
        assertAngles(8400, 277.35f, .15f);
    }

    @Test
    public void diagonalCornersFitInOffsetNonSquareAndConstrainedBounds() {
        for (float density : new float[] {1, 1.5f, 3}) {
            for (int[] bounds : new int[][] {{10, 20, 110, 100}, {7, 9, 23, 39}}) {
                RotatingSquaresLoadingDrawable drawable = new RotatingSquaresLoadingDrawable(density);
                drawable.setBounds(bounds[0], bounds[1], bounds[2], bounds[3]);
                drawable.start();
                org.robolectric.Shadows.shadowOf(Looper.getMainLooper())
                        .idleFor(Duration.ofMillis(875));
                RecordingCanvas canvas = new RecordingCanvas();
                drawable.draw(canvas);
                assertEquals(2, canvas.squares.size());
                for (Square square : canvas.squares) {
                    float halfOuterSide = square.right + square.paint.getStrokeWidth() / 2;
                    double radians = Math.toRadians(square.angle);
                    double extent = halfOuterSide *
                            (Math.abs(Math.cos(radians)) + Math.abs(Math.sin(radians)));
                    assertTrue(canvas.centerX - extent > bounds[0]);
                    assertTrue(canvas.centerX + extent < bounds[2]);
                    assertTrue(canvas.centerY - extent > bounds[1]);
                    assertTrue(canvas.centerY + extent < bounds[3]);
                }
                drawable.stop();
            }
        }
    }

    private static void assertAngles(long elapsed, float angle, float tolerance) {
        RotatingSquaresLoadingDrawable drawable = new RotatingSquaresLoadingDrawable(1);
        drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        drawable.start();
        org.robolectric.Shadows.shadowOf(Looper.getMainLooper())
                .idleFor(Duration.ofMillis(elapsed));
        RecordingCanvas canvas = new RecordingCanvas();
        drawable.draw(canvas);
        assertEquals("Two square outlines at " + elapsed + "ms", 2, canvas.squares.size());
        assertEquals("White rotation at " + elapsed + "ms",
                angle, canvas.squares.get(0).angle, tolerance);
        assertEquals("Red rotation at " + elapsed + "ms",
                360 - angle, canvas.squares.get(1).angle, tolerance);
        drawable.stop();
    }

    private static final class RecordingCanvas extends Canvas {
        final List<Square> squares = new ArrayList<>();
        float centerX;
        float centerY;
        float angle;

        @Override public void translate(float x, float y) {
            centerX = x;
            centerY = y;
        }

        @Override public void rotate(float degrees) {
            angle = degrees;
        }

        @Override public void drawRect(float left, float top, float right, float bottom, Paint paint) {
            squares.add(new Square(left, top, right, bottom, angle, new Paint(paint)));
        }
    }

    private static final class Square {
        final float left;
        final float top;
        final float right;
        final float bottom;
        final float angle;
        final Paint paint;

        Square(float left, float top, float right, float bottom, float angle, Paint paint) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.angle = angle;
            this.paint = paint;
        }
    }
}
