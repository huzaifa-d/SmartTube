package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

public final class BrowseVideoCardPresenter extends VideoCardPresenter {
    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        ViewHolder holder = super.onCreateViewHolder(parent);
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        TextView title = card.findViewById(R.id.title_text);
        TextView content = card.findViewById(R.id.content_text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextSize(16);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setSingleLine(false);
        title.setLines(2);
        content.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        content.setTextSize(12);
        content.setEllipsize(TextUtils.TruncateAt.END);
        content.setSingleLine(true);
        View info = card.findViewById(R.id.info_field);
        info.setPadding(dp(card, 4), dp(card, 8), dp(card, 4), dp(card, 6));
        ViewGroup.LayoutParams infoParams = info.getLayoutParams();
        infoParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        info.setLayoutParams(infoParams);
        RelativeLayout.LayoutParams titleParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        title.setLayoutParams(titleParams);
        RelativeLayout.LayoutParams contentParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        contentParams.addRule(RelativeLayout.BELOW, R.id.title_text);
        contentParams.topMargin = dp(card, 4);
        content.setLayoutParams(contentParams);
        if (Build.VERSION.SDK_INT >= 21) {
            roundImage(card.findViewById(R.id.main_image_wrapper));
        }
        updateCardBackgroundColor(card, false);
        return holder;
    }

    @android.annotation.TargetApi(21)
    private void roundImage(View image) {
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(view, 8));
            }
        });
        image.setClipToOutline(true);
    }

    @Override
    protected void updateCardBackgroundColor(ComplexImageCardView view, boolean selected) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(15, 15, 15));
        background.setCornerRadius(dp(view, 8));
        view.setBackground(background);
        GradientDrawable outline = new GradientDrawable();
        outline.setColor(Color.TRANSPARENT);
        outline.setCornerRadius(dp(view, 8));
        outline.setStroke(dp(view, 2), selected ? Color.WHITE : Color.TRANSPARENT);
        view.setForeground(outline);
        View info = view.findViewById(R.id.info_field);
        if (info != null) {
            info.setBackgroundColor(Color.TRANSPARENT);
        }
        TextView title = view.findViewById(R.id.title_text);
        if (title != null) {
            title.setTextColor(Color.rgb(241, 241, 241));
        }
        TextView content = view.findViewById(R.id.content_text);
        if (content != null) {
            content.setTextColor(Color.rgb(170, 170, 170));
        }
    }

    @Override
    protected boolean isCardMultilineTitleEnabled(Context context) {
        return true;
    }

    @Override
    protected boolean isCardMultilineSubtitleEnabled(Context context) {
        return false;
    }

    @Override
    protected boolean isCardTextAutoScrollEnabled(Context context) {
        return false;
    }

    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        Pair<Integer, Integer> size = super.getCardDimensPx(context);
        return new Pair<>(size.first, Math.round(size.first * 9f / 16f));
    }
}
