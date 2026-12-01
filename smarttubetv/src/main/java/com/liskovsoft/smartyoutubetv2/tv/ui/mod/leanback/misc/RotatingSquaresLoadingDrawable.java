package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.animation.Interpolator;

import androidx.core.view.animation.PathInterpolatorCompat;

public final class RotatingSquaresLoadingDrawable extends Drawable implements Animatable, Runnable {
    private static final long ROTATION_MS = 7000;
    private static final Interpolator EASING = PathInterpolatorCompat.create(.42f, 0, .58f, 1);
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float mSquareSize;
    private final float mStrokeWidth;
    private final int mSize;
    private boolean mRunning;
    private long mStartTime;
    private int mAlpha = 255;

    public RotatingSquaresLoadingDrawable(float density) {
        mSquareSize = 48 * density;
        mStrokeWidth = 2 * density;
        // A rotating square needs its diagonal plus an antialias gutter.
        mSize = (int) Math.ceil(mSquareSize * Math.sqrt(2)) + 2;
        mPaint.setStyle(Paint.Style.STROKE);
    }

    @Override
    public void draw(Canvas canvas) {
        if (getBounds().isEmpty()) {
            return;
        }
        float scale = Math.min(1f, Math.min(getBounds().width(), getBounds().height()) / (float) mSize);
        mPaint.setStrokeWidth(mStrokeWidth * scale);
        float edge = (mSquareSize * scale - mPaint.getStrokeWidth()) / 2;
        long elapsed = mRunning ? (SystemClock.uptimeMillis() - mStartTime) % (ROTATION_MS * 2) : 0;
        float progress = elapsed <= ROTATION_MS
                ? elapsed / (float) ROTATION_MS : 2 - elapsed / (float) ROTATION_MS;
        // CSS easing restarts at each quarter-turn keyframe, not just at each full turn.
        float step = progress * 4;
        int quarter = Math.min(3, (int) step);
        float angle = 90 * (quarter + EASING.getInterpolation(step - quarter));
        int saved = canvas.save();
        canvas.translate(getBounds().exactCenterX(), getBounds().exactCenterY());
        drawSquare(canvas, edge, angle, Color.WHITE);
        drawSquare(canvas, edge, 360 - angle, 0xffff3d00);
        canvas.restoreToCount(saved);
    }

    private void drawSquare(Canvas canvas, float edge, float angle, int color) {
        int saved = canvas.save();
        canvas.rotate(angle);
        mPaint.setColor(color);
        mPaint.setAlpha(mAlpha);
        canvas.drawRect(-edge, -edge, edge, edge, mPaint);
        canvas.restoreToCount(saved);
    }

    @Override public void start() {
        if (!mRunning) {
            mRunning = true;
            mStartTime = SystemClock.uptimeMillis();
            run();
        }
    }

    @Override public void stop() {
        mRunning = false;
        unscheduleSelf(this);
    }

    @Override public boolean isRunning() {
        return mRunning;
    }

    @Override public void run() {
        if (mRunning) {
            invalidateSelf();
            scheduleSelf(this, SystemClock.uptimeMillis() + 16);
        }
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        if (!visible) {
            stop();
        } else if (restart) {
            stop();
            start();
        }
        return changed;
    }

    @Override public void setAlpha(int alpha) {
        mAlpha = alpha;
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter filter) {
        mPaint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override public int getIntrinsicWidth() {
        return mSize;
    }

    @Override public int getIntrinsicHeight() {
        return mSize;
    }
}
