package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** A browse root owns the pair; cards only sample it, never decode or blur it. */
public final class BrowseBackdrop {
    private final Bitmap mWallpaper;
    private final Bitmap mBlurred;
    private final Paint mImagePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF mDestination = new RectF();

    public BrowseBackdrop(Resources resources) {
        this(BitmapFactory.decodeResource(resources, R.drawable.browse_wallpaper),
                BitmapFactory.decodeResource(resources, R.drawable.browse_wallpaper_blurred));
    }

    BrowseBackdrop(Bitmap wallpaper, Bitmap blurred) {
        mWallpaper = wallpaper;
        mBlurred = blurred;
        mImagePaint.setAlpha(77);
    }

    void draw(Canvas canvas, int width, int height, boolean blurred) {
        Bitmap image = blurred ? mBlurred : mWallpaper;
        float scale = Math.max((float) width / image.getWidth(), (float) height / image.getHeight());
        float x = (width - image.getWidth() * scale) / 2f;
        float y = (height - image.getHeight() * scale) / 2f;
        mDestination.set(x, y, width - x, height - y);
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(image, null, mDestination, mImagePaint);
    }

    public Drawable wallpaper(View root) {
        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                BrowseBackdrop.this.draw(canvas, root.getWidth(), root.getHeight(), false);
            }

            @Override public void setAlpha(int alpha) { }
            @Override public void setColorFilter(ColorFilter filter) { }
            @Override public int getOpacity() { return PixelFormat.OPAQUE; }
        };
    }

    public static void refresh(View view) {
        if (view.getBackground() instanceof Frost) {
            ((Frost) view.getBackground()).refresh();
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                refresh(group.getChildAt(i));
            }
        }
    }

    static boolean toAncestor(View view, View ancestor, Matrix matrix) {
        if (view == ancestor) {
            return true;
        }
        if (!(view.getParent() instanceof View)) {
            return false;
        }
        View parent = (View) view.getParent();
        if (!toAncestor(parent, ancestor, matrix)) {
            return false;
        }
        matrix.preTranslate(view.getLeft() - parent.getScrollX(), view.getTop() - parent.getScrollY());
        matrix.preConcat(view.getMatrix());
        return true;
    }

    public static final class Frost extends Drawable {
        private final View mCard;
        private final Paint mTint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mImage = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint mBlack = new Paint();
        private final RectF mBounds = new RectF();
        private final Matrix mToRoot = new Matrix();
        private final Matrix mInverse = new Matrix();
        private final Matrix mPrevious = new Matrix();
        private final Matrix mBitmapToCard = new Matrix();
        private BitmapShader mShader;
        private BrowseBackdrop mSource;
        private float mRadius;
        private BrowseNavigationLayout mRoot;
        private int mRootWidth;
        private int mRootHeight;
        private boolean mSelected;

        public Frost(View card, boolean selected) {
            mCard = card;
            mBlack.setColor(Color.BLACK);
            mImage.setAlpha(77);
            setSelected(selected);
        }

        public void setSelected(boolean selected) {
            mSelected = selected;
            mTint.setColor(Color.argb(selected ? 153 : 133, 20, 13, 21));
            updateSheen();
            invalidateSelf();
        }

        private void updateSheen() {
            if (mBounds.width() > 0 && mBounds.height() > 0) {
                float end = (mBounds.width() + mBounds.height()) * .65f / 2f;
                mSheen.setShader(new LinearGradient(mBounds.left, mBounds.top,
                        mBounds.left + end, mBounds.top + end,
                        Color.argb(mSelected ? 22 : 19, 255, 255, 255),
                        Color.TRANSPARENT, Shader.TileMode.CLAMP));
            }
        }

        void refresh() {
            View ancestor = mCard;
            while (ancestor != null && !(ancestor instanceof BrowseNavigationLayout)) {
                ancestor = ancestor.getParent() instanceof View ? (View) ancestor.getParent() : null;
            }
            mRoot = (BrowseNavigationLayout) ancestor;
            mToRoot.reset();
            if (mRoot != null && toAncestor(mCard, mRoot, mToRoot) && mToRoot.invert(mInverse)
                    && (!mPrevious.equals(mToRoot)
                    || mRootWidth != mRoot.getWidth() || mRootHeight != mRoot.getHeight())) {
                mPrevious.set(mToRoot);
                mRootWidth = mRoot.getWidth();
                mRootHeight = mRoot.getHeight();
                invalidateSelf();
            }
        }

        @Override
        protected void onBoundsChange(android.graphics.Rect bounds) {
            mBounds.set(bounds);
            mRadius = 13 * mCard.getResources().getDisplayMetrics().density;
            updateSheen();
        }

        @Override
        public void draw(Canvas canvas) {
            refresh();
            canvas.drawRoundRect(mBounds, mRadius, mRadius, mBlack);
            if (mRoot != null) {
                if (mSource != mRoot.backdrop()) {
                    mSource = mRoot.backdrop();
                    mShader = new BitmapShader(mSource.mBlurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                    mImage.setShader(mShader);
                }
                Bitmap image = mSource.mBlurred;
                float scale = Math.max((float) mRoot.getWidth() / image.getWidth(),
                        (float) mRoot.getHeight() / image.getHeight());
                mBitmapToCard.setScale(scale, scale);
                mBitmapToCard.postTranslate((mRoot.getWidth() - image.getWidth() * scale) / 2f,
                        (mRoot.getHeight() - image.getHeight() * scale) / 2f);
                // Cancel focus/ancestor transforms, including scrolling, before sampling.
                mBitmapToCard.postConcat(mInverse);
                mShader.setLocalMatrix(mBitmapToCard);
                canvas.drawRoundRect(mBounds, mRadius, mRadius, mImage);
            }
            canvas.drawRoundRect(mBounds, mRadius, mRadius, mTint);
            canvas.drawRoundRect(mBounds, mRadius, mRadius, mSheen);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
