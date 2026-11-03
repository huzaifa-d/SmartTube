package com.liskovsoft.smartyoutubetv2.tv.presenter;

import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.ObjectAdapter;
import java.util.IdentityHashMap;
import java.util.Map;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomListRowPresenter extends ListRowPresenter {
    private final Map<RowPresenter.ViewHolder, BrowseRowSizing> mSizing = new IdentityHashMap<>();
    private final boolean mBrowse;

    public CustomListRowPresenter() {
        this(false);
    }

    public CustomListRowPresenter(boolean browse) {
        super(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);
        mBrowse = browse;
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);
        if (browse) {
            enableChildRoundedCorners(false);
            setShadowEnabled(false);
        }
    }

    @Override
    protected void onBindRowViewHolder(RowPresenter.ViewHolder holder, Object item) {
        if (!mBrowse) {
            super.onBindRowViewHolder(holder, item);
            return;
        }
        BrowseRowSizing previous = mSizing.remove(holder);
        if (previous != null) {
            previous.dispose();
        }
        ObjectAdapter items = ((ListRow) item).getAdapter();
        BrowseVideoCardPresenter browsePresenter = null;
        androidx.leanback.widget.Presenter[] presenters = items.getPresenterSelector().getPresenters();
        if (presenters != null) {
            for (androidx.leanback.widget.Presenter presenter : presenters) {
                if (presenter instanceof BrowseVideoCardPresenter) {
                    browsePresenter = (BrowseVideoCardPresenter) presenter;
                    break;
                }
            }
        }
        if (browsePresenter != null) {
            mSizing.put(holder, new BrowseRowSizing((ListRowPresenter.ViewHolder) holder, items,
                    browsePresenter));
        } else if (previous != null) {
            ((ListRowPresenter.ViewHolder) holder).getGridView().setRowHeight(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        super.onBindRowViewHolder(holder, item);
    }

    @Override
    protected void onUnbindRowViewHolder(RowPresenter.ViewHolder holder) {
        BrowseRowSizing sizing = mSizing.remove(holder);
        if (sizing != null) {
            sizing.dispose();
        }
        super.onUnbindRowViewHolder(holder);
    }
}
