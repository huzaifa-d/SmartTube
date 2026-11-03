package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.util.Pair;
import android.view.View;
import android.widget.FrameLayout;

import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.ObjectAdapter;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

/** Reserve the native focus zoom envelope of the widest selected card. */
final class BrowseRowSizing extends ObjectAdapter.DataObserver {
    private final ListRowPresenter.ViewHolder mRow;
    private final ObjectAdapter mItems;
    private final BrowseVideoCardPresenter mPresenter;
    private final ComplexImageCardView mProbe;
    private final int mHorizontalSpacing;
    private int mWidth;
    private int mHeight;
    int measurements;

    BrowseRowSizing(ListRowPresenter.ViewHolder row, ObjectAdapter items, BrowseVideoCardPresenter presenter) {
        mRow = row;
        mItems = items;
        mPresenter = presenter;
        mHorizontalSpacing = row.getGridView().getHorizontalSpacing();
        mProbe = (ComplexImageCardView) presenter.onCreateViewHolder(new FrameLayout(row.view.getContext())).view;
        mProbe.setSelected(true);
        items.registerObserver(this);
        update();
    }

    private void update() {
        Pair<Integer, Integer> size = mPresenter.getCardDimensPx(mProbe.getContext());
        if (mWidth == size.first && mHeight > 0) {
            return;
        }
        mWidth = size.first;
        mProbe.setMainImageDimensions(size.first, size.second);
        mProbe.findViewById(R.id.browse_card_details).setVisibility(View.VISIBLE);
        mProbe.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        measurements++;
        float zoom = mProbe.getResources().getFraction(R.fraction.lb_focus_zoom_factor_small, 1, 1);
        // During focus transfer both neighbours may still be zoomed.
        mRow.getGridView().setHorizontalSpacing(Math.max(mHorizontalSpacing,
                (int) Math.ceil(mProbe.getMeasuredWidth() * (zoom - 1))));
        int height = (int) Math.ceil(mProbe.getMeasuredHeight() * zoom);
        if (mHeight != height) {
            mHeight = height;
            mRow.getGridView().setRowHeight(height > 0 ? height : android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @Override public void onChanged() {
        update();
    }

    @Override public void onItemRangeInserted(int start, int count) {
        update();
    }

    @Override public void onItemMoved(int from, int to) {
        // Content and its maximum measured height have not changed.
    }

    void dispose() {
        mItems.unregisterObserver(this);
        mRow.getGridView().setHorizontalSpacing(mHorizontalSpacing);
        mPresenter.onUnbindViewHolder(new androidx.leanback.widget.Presenter.ViewHolder(mProbe));
    }
}
