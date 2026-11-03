package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

// Like the other native TV labels, this uses a Leanback theme, not an AppCompat theme.
@SuppressLint("AppCompatCustomView")
public final class BrowseFadingTitleView extends TextView {
    private final RectF mFadeBounds = new RectF();
    private final Paint mFadePaint = new Paint();
    private final Paint.FontMetricsInt mFontMetrics = new Paint.FontMetricsInt();
    private final LinearGradient mFadeShader = new LinearGradient(0, 0, 1, 0,
            Color.BLACK, Color.TRANSPARENT, Shader.TileMode.CLAMP);
    private final Matrix mFadeMatrix = new Matrix();
    private final int mFadeLength;
    private boolean mExpanded;

    public BrowseFadingTitleView(Context context) {
        super(context);
        setExpanded(false);
        setGravity(Gravity.START | Gravity.TOP);
        mFadeLength = Math.round(28 * getResources().getDisplayMetrics().density);
        setFadingEdgeLength(mFadeLength);
        mFadePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        mFadePaint.setShader(mFadeShader);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        getPaint().getFontMetricsInt(mFontMetrics);
        int fontPadding = getIncludeFontPadding()
                ? mFontMetrics.bottom - mFontMetrics.descent + mFontMetrics.ascent - mFontMetrics.top : 0;
        int height = 2 * getLineHeight() + fontPadding
                + getCompoundPaddingTop() + getCompoundPaddingBottom();
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(
                resolveSize(height, heightMeasureSpec), MeasureSpec.EXACTLY));
    }

    public void setExpanded(boolean expanded) {
        mExpanded = expanded;
        setSingleLine(!expanded);
        setMinLines(2);
        setMaxLines(expanded ? 2 : 1);
        setEllipsize(null);
        setHorizontalFadingEdgeEnabled(!expanded);
        requestLayout();
        invalidate();
    }

    @Override
    protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter);
        if (mFadeBounds != null) {
            mFadeBounds.setEmpty();
        }
        // TextView can skip layout when replacement text fits the same fixed-size label.
        requestLayout();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        mFadeBounds.setEmpty();
        if (!mExpanded || getLayout() == null || getLayout().getLineCount() < 2) {
            return;
        }
        boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        float textLeft = getCompoundPaddingLeft();
        float textRight = getWidth() - getCompoundPaddingRight();
        if (getLayout().getLineCount() <= 2 && getLayout().getLineEnd(1) >= getText().length()
                && getLayout().getLineWidth(1) <= textRight - textLeft) {
            return;
        }
        float length = mFadeLength;
        float fadeLeft = rtl ? textLeft : Math.max(textLeft, textRight - length);
        float fadeRight = rtl ? Math.min(textRight, textLeft + length) : textRight;
        mFadeBounds.set(fadeLeft, getCompoundPaddingTop() + getLayout().getLineTop(1),
                fadeRight, getCompoundPaddingTop() + getLayout().getLineBottom(1));
        if (!mFadeBounds.isEmpty()) {
            mFadeMatrix.setScale(rtl ? fadeLeft - fadeRight : fadeRight - fadeLeft, 1);
            mFadeMatrix.postTranslate(rtl ? fadeRight : fadeLeft, 0);
            mFadeShader.setLocalMatrix(mFadeMatrix);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mFadeBounds.isEmpty()) {
            super.onDraw(canvas);
            return;
        }
        // Isolate the text so the alpha mask cannot erase the card behind it.
        int saved = canvas.saveLayer(0, 0, getWidth(), getHeight(), null, Canvas.ALL_SAVE_FLAG);
        super.onDraw(canvas);
        canvas.drawRect(mFadeBounds, mFadePaint);
        canvas.restoreToCount(saved);
    }

    private boolean overflows() {
        return getLayout() != null && getLayout().getLineCount() > 0
                && getLayout().getLineWidth(0)
                > getWidth() - getCompoundPaddingLeft() - getCompoundPaddingRight();
    }

    @Override
    protected float getLeftFadingEdgeStrength() {
        return getLayoutDirection() == View.LAYOUT_DIRECTION_RTL && overflows() ? 1 : 0;
    }

    @Override
    protected float getRightFadingEdgeStrength() {
        return getLayoutDirection() != View.LAYOUT_DIRECTION_RTL && overflows() ? 1 : 0;
    }
}
