package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.graphics.Matrix;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

import androidx.leanback.widget.VerticalGridView;

/** Page through a card taller than the viewport before navigating to another row. */
public final class BrowseCardNavigation implements View.OnKeyListener {
    private final Matrix mTransform = new Matrix();
    private final RectF mBounds = new RectF();
    private int mConsumedKey;

    @Override
    public boolean onKey(View card, int key, KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_UP) {
            if (mConsumedKey == key) {
                mConsumedKey = 0;
                return true;
            }
            return false;
        }
        if (!card.isSelected() || (key != KeyEvent.KEYCODE_DPAD_DOWN && key != KeyEvent.KEYCODE_DPAD_UP)) {
            return false;
        }
        View ancestor = card;
        while (ancestor != null && !(ancestor instanceof VerticalGridView)) {
            ancestor = ancestor.getParent() instanceof View ? (View) ancestor.getParent() : null;
        }
        if (ancestor == null) {
            return false;
        }
        VerticalGridView grid = (VerticalGridView) ancestor;
        mTransform.reset();
        BrowseBackdrop.toAncestor(card, grid, mTransform);
        mBounds.set(0, 0, card.getWidth(), card.getHeight());
        mTransform.mapRect(mBounds);
        int top = grid.getPaddingTop();
        int bottom = grid.getHeight() - grid.getPaddingBottom();
        int viewport = bottom - top;
        if (viewport <= 0 || mBounds.height() <= viewport) {
            return false;
        }
        int delta = key == KeyEvent.KEYCODE_DPAD_DOWN
                ? Math.max(0, (int) Math.ceil(mBounds.bottom - bottom))
                : Math.min(0, (int) Math.floor(mBounds.top - top));
        delta = Math.max(-viewport / 2, Math.min(viewport / 2, delta));
        if (delta == 0) {
            return false;
        }
        float oldTop = mBounds.top;
        grid.scrollBy(0, delta);
        mTransform.reset();
        BrowseBackdrop.toAncestor(card, grid, mTransform);
        mBounds.set(0, 0, card.getWidth(), card.getHeight());
        mTransform.mapRect(mBounds);
        if (Math.abs(mBounds.top - oldTop) < .5f) {
            return false;
        }
        mConsumedKey = key;
        return true;
    }
}
