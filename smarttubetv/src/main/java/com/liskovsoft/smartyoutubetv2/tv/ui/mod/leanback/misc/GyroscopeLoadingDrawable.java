package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.graphics.Canvas;
import android.graphics.Camera;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Region;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/** Native adaptation of CSS Loaders circle26; attribution is in browse-loader-MIT-LICENSE.txt. */
public final class GyroscopeLoadingDrawable extends Drawable implements Animatable, Runnable {
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera mCamera = new Camera();
    private final Matrix mProjection = new Matrix();
    private final Path mCircle = new Path();
    private final float mOffset;
    private static final float[] X = {1, 1, 0, -1, -1, -1, 0, 1, 1};
    private static final float[] Y = {0, 1, 1, 1, 0, -1, -1, -1, 0};
    private final int mSize;
    private boolean mRunning;
    private long mStartTime;
    private int mAlpha = 255;

    public GyroscopeLoadingDrawable(float density) {
        mSize = Math.round(48 * density);
        mOffset = 3 * density;
    }

    @Override
    public void draw(Canvas canvas) {
        float radius = Math.min(getBounds().width(), getBounds().height()) / 2f - mOffset * 2;
        if (radius <= 0) {
            return;
        }
        float phase = ((SystemClock.uptimeMillis() - mStartTime) % 1000) / 1000f;
        int saved = canvas.save();
        canvas.translate(getBounds().exactCenterX(), getBounds().exactCenterY());
        canvas.rotate(45);
        drawOrbit(canvas, radius, phase, Color.RED, true);
        drawOrbit(canvas, radius, (phase + .6f) % 1, Color.WHITE, false);
        canvas.restoreToCount(saved);
    }

    private void drawOrbit(Canvas canvas, float radius, float phase, int color, boolean tiltX) {
        float step = phase * 8;
        int index = (int) step;
        float fraction = step - index;
        float x = (X[index] + (X[index + 1] - X[index]) * fraction) * mOffset;
        float y = (Y[index] + (Y[index + 1] - Y[index]) * fraction) * mOffset;
        int saved = canvas.save();
        mCamera.save();
        if (tiltX) {
            mCamera.rotateX(70);
        } else {
            mCamera.rotateY(70);
        }
        mCamera.getMatrix(mProjection);
        mCamera.restore();
        canvas.concat(mProjection);
        mCircle.reset();
        mCircle.addCircle(0, 0, radius, Path.Direction.CW);
        canvas.clipPath(mCircle, Region.Op.DIFFERENCE);
        mPaint.setColor(color);
        mPaint.setAlpha(mAlpha);
        canvas.drawCircle(x, y, radius, mPaint);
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
