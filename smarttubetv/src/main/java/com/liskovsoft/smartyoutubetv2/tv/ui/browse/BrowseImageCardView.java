package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

/** Browse keeps side details and its full-width title inside the selected card. */
public class BrowseImageCardView extends ComplexImageCardView {
    private int mBaseWidth;
    private int mBodyHeight;
    private final android.graphics.Path mClip = new android.graphics.Path();
    private final android.graphics.RectF mClipBounds = new android.graphics.RectF();
    private final android.graphics.RectF mImageBounds = new android.graphics.RectF();
    private final android.graphics.Path mImageClip = new android.graphics.Path();

    public BrowseImageCardView(Context context) {
        super(context);
        RelativeLayout info = findViewById(R.id.info_field);
        replaceLabel(info, R.id.title_text);
        replaceLabel(info, R.id.content_text);
    }

    private void replaceLabel(RelativeLayout info, int id) {
        info.removeView(info.findViewById(id));
        TextView label = id == R.id.title_text
                ? new BrowseFadingTitleView(getContext()) : new TextView(getContext());
        label.setId(id);
        info.addView(label);
    }

    @Override
    protected void dispatchDraw(android.graphics.Canvas canvas) {
        // BaseCardView sends synthetic zero-size callbacks after layout; use actual bounds.
        if (mClipBounds.right != getWidth() || mClipBounds.bottom != getHeight()) {
            mClipBounds.set(0, 0, getWidth(), getHeight());
            mClip.reset();
            float radius = 13 * getResources().getDisplayMetrics().density;
            mClip.addRoundRect(mClipBounds, radius, radius, android.graphics.Path.Direction.CW);
        }
        int saved = canvas.save();
        canvas.clipPath(mClip);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(saved);
    }

    @Override
    protected boolean drawChild(android.graphics.Canvas canvas, android.view.View child, long time) {
        if (child.getId() != R.id.main_image_wrapper) {
            return super.drawChild(canvas, child, time);
        }
        if (mImageBounds.left != child.getLeft() || mImageBounds.top != child.getTop()
                || mImageBounds.right != child.getRight() || mImageBounds.bottom != child.getBottom()) {
            mImageBounds.set(child.getLeft(), child.getTop(), child.getRight(), child.getBottom());
            mImageClip.reset();
            float radius = 10 * getResources().getDisplayMetrics().density;
            mImageClip.addRoundRect(mImageBounds, radius, radius, android.graphics.Path.Direction.CW);
        }
        int saved = canvas.save();
        canvas.clipPath(mImageClip);
        boolean result = super.drawChild(canvas, child, time);
        canvas.restoreToCount(saved);
        return result;
    }

    @Override
    public void setTitleText(CharSequence text) {
        ((TextView) findViewById(R.id.title_text)).setText(text);
    }

    @Override
    public void setMainImageDimensions(int width, int height) {
        mBaseWidth = width;
        int innerWidth = Math.max(1, width - getPaddingLeft() - getPaddingRight());
        mBodyHeight = Math.round(innerWidth * 9f / 16f);
        super.setMainImageDimensions(innerWidth, Math.round(innerWidth * 9f / 16f));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        View image = findViewById(R.id.main_image_wrapper);
        View info = findViewById(R.id.info_field);
        View details = findViewById(R.id.browse_card_details);
        // Custom measurement replaces BaseCardView's visibility forwarding to the inner image.
        image.setVisibility(VISIBLE);
        boolean expanded = details != null && details.getVisibility() == VISIBLE;
        int padding = getPaddingLeft() + getPaddingRight();
        int baseWidth = mBaseWidth > 0 ? mBaseWidth
                : getResources().getDimensionPixelSize(R.dimen.card_width);
        int gap = expanded ? Math.round(12 * getResources().getDisplayMetrics().density) : 0;
        int width = resolveSize(baseWidth + (expanded ? baseWidth - padding + gap : 0),
                widthMeasureSpec);
        int innerWidth = Math.max(1, width - padding);
        int imageWidth = expanded ? Math.max(1, (innerWidth - gap) / 2) : innerWidth;
        int imageHeight = Math.round(imageWidth * 9f / 16f);
        if (getMainImageView().getLayoutParams().width != imageWidth
                || getMainImageView().getLayoutParams().height != imageHeight) {
            super.setMainImageDimensions(imageWidth, imageHeight);
        }
        image.measure(MeasureSpec.makeMeasureSpec(imageWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(imageHeight, MeasureSpec.EXACTLY));
        int bodyHeight = Math.max(mBodyHeight, imageHeight);
        if (expanded) {
            details.measure(MeasureSpec.makeMeasureSpec(Math.max(1, innerWidth - imageWidth - gap),
                            MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(bodyHeight, MeasureSpec.EXACTLY));
        }
        info.measure(MeasureSpec.makeMeasureSpec(innerWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        setMeasuredDimension(width, resolveSize(bodyHeight + info.getMeasuredHeight()
                + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
        setPivotX(width / 2f);
        setPivotY(getPaddingTop() + bodyHeight / 2f);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        View image = findViewById(R.id.main_image_wrapper);
        View info = findViewById(R.id.info_field);
        View details = findViewById(R.id.browse_card_details);
        int innerRight = getWidth() - getPaddingRight();
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        int imageLeft = rtl ? innerRight - image.getMeasuredWidth() : getPaddingLeft();
        image.layout(imageLeft, getPaddingTop(), imageLeft + image.getMeasuredWidth(),
                getPaddingTop() + image.getMeasuredHeight());
        int bodyHeight = Math.max(mBodyHeight, image.getMeasuredHeight());
        if (details != null && details.getVisibility() == VISIBLE) {
            int detailsLeft = rtl ? getPaddingLeft() : innerRight - details.getMeasuredWidth();
            details.layout(detailsLeft, getPaddingTop(), detailsLeft + details.getMeasuredWidth(),
                    getPaddingTop() + bodyHeight);
        }
        int infoTop = getPaddingTop() + bodyHeight;
        info.layout(getPaddingLeft(), infoTop, innerRight, infoTop + info.getMeasuredHeight());
    }

    @Override
    public CharSequence getTitleText() {
        return ((TextView) findViewById(R.id.title_text)).getText();
    }

    @Override
    public void setContentText(CharSequence text) {
        ((TextView) findViewById(R.id.content_text)).setText(text);
    }

    @Override
    public void setBadgeColor(int color) {
        super.setBadgeColor(color);
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(4 * getResources().getDisplayMetrics().density);
        findViewById(R.id.extra_text_badge).setBackground(background);
    }

    @Override
    public CharSequence getContentText() {
        return ((TextView) findViewById(R.id.content_text)).getText();
    }
}
