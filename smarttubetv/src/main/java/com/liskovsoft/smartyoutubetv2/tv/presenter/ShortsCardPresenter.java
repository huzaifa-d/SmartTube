package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.util.Pair;
import android.view.View;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

public class ShortsCardPresenter extends VideoCardPresenter {
    @Override
    protected ComplexImageCardView createCardView(Context context) {
        return new ComplexImageCardView(context) {
            private final android.graphics.Path clip = new android.graphics.Path();
            private final android.graphics.RectF bounds = new android.graphics.RectF();

            @Override
            public void setSelected(boolean selected) {
                updateCardBackgroundColor(this, selected);
                super.setSelected(selected);
            }

            @Override
            protected boolean drawChild(android.graphics.Canvas canvas, View child, long time) {
                if (child.getId() != R.id.main_image_wrapper) {
                    return super.drawChild(canvas, child, time);
                }
                if (bounds.left != child.getLeft() || bounds.top != child.getTop()
                        || bounds.right != child.getRight() || bounds.bottom != child.getBottom()) {
                    bounds.set(child.getLeft(), child.getTop(), child.getRight(), child.getBottom());
                    clip.reset();
                    float radius = 14 * getResources().getDisplayMetrics().density;
                    clip.addRoundRect(bounds, radius, radius, android.graphics.Path.Direction.CW);
                }
                int saved = canvas.save();
                canvas.clipPath(clip);
                boolean result = super.drawChild(canvas, child, time);
                canvas.restoreToCount(saved);
                return result;
            }
        };
    }

    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        return GridFragmentHelper.getCardDimensPx(context, R.dimen.shorts_card_width, R.dimen.shorts_card_height, MainUIData.instance(context).getVideoGridScale());
    }
}
