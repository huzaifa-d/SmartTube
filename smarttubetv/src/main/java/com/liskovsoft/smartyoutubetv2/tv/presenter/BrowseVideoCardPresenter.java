package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.os.Build;
import android.text.TextUtils;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.KeyEvent;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.view.Gravity;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseBackdrop;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseCardNavigation;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseImageCardView;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFadingTitleView;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFonts;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseChannelAvatars;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

public final class BrowseVideoCardPresenter extends VideoCardPresenter {
    @Override
    protected ComplexImageCardView createCardView(Context context) {
        return new BrowseImageCardView(context) {
            @Override
            public void setSelected(boolean selected) {
                if (isSelected() == selected) {
                    super.setSelected(selected);
                    return;
                }
                updateCardBackgroundColor(this, selected);
                super.setSelected(selected);
                updateSideDetails(this, selected);
                requestLayout();
            }

            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                return onCardKeyEvent(this, event) || super.dispatchKeyEvent(event);
            }
        };
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        ViewHolder holder = super.onCreateViewHolder(parent);
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        card.setPadding(dp(card, 5), dp(card, 5), dp(card, 5), dp(card, 5));
        card.setInfoVisibility(ComplexImageCardView.CARD_REGION_VISIBLE_ALWAYS);
        card.setTag(R.id.browse_card_navigation, new BrowseCardNavigation());
        TextView title = card.findViewById(R.id.title_text);
        TextView content = card.findViewById(R.id.content_text);
        title.setTypeface(BrowseFonts.medium(card.getContext()));
        title.setTextSize(16);
        title.setEllipsize(null);
        ((BrowseFadingTitleView) title).setExpanded(false);
        content.setTypeface(BrowseFonts.regular(card.getContext()));
        content.setTextSize(12);
        content.setEllipsize(null);
        content.setSingleLine(false);
        content.setMaxLines(Integer.MAX_VALUE);
        ((TextView) card.findViewById(R.id.extra_text_badge)).setTypeface(BrowseFonts.regular(card.getContext()));
        View info = card.findViewById(R.id.info_field);
        info.setPadding(dp(card, 4), dp(card, 8), dp(card, 4), dp(card, 6));
        ViewGroup.LayoutParams infoParams = info.getLayoutParams();
        infoParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        info.setLayoutParams(infoParams);
        RelativeLayout.LayoutParams titleParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        title.setLayoutParams(titleParams);
        LinearLayout uploader = new LinearLayout(card.getContext());
        uploader.setId(R.id.browse_card_uploader);
        uploader.setOrientation(LinearLayout.HORIZONTAL);
        uploader.setGravity(Gravity.CENTER_VERTICAL);
        ((RelativeLayout) info).removeView(content);
        ImageView avatar = new ImageView(card.getContext());
        avatar.setId(R.id.browse_card_avatar);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        uploader.addView(avatar, new LinearLayout.LayoutParams(dp(card, 18), dp(card, 18)));
        LinearLayout.LayoutParams authorParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        authorParams.setMarginStart(dp(card, 5));
        uploader.addView(content, authorParams);
        LinearLayout detailsBody = new LinearLayout(card.getContext());
        detailsBody.setOrientation(LinearLayout.VERTICAL);
        detailsBody.setPadding(0, dp(card, 8), 0, dp(card, 8));
        detailsBody.addView(uploader, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        uploader.setVisibility(View.GONE);
        TextView stats = new TextView(card.getContext());
        stats.setId(R.id.browse_card_stats);
        stats.setTextSize(12);
        stats.setTypeface(BrowseFonts.regular(card.getContext()));
        stats.setTextColor(0xffece6eb);
        stats.setPadding(0, dp(card, 6), 0, 0);
        stats.setBackground(new android.graphics.drawable.Drawable() {
            private final android.graphics.Paint line = new android.graphics.Paint();
            @Override public void draw(android.graphics.Canvas canvas) {
                line.setColor(0x30ffffff);
                line.setStrokeWidth(Math.max(1, dp(stats, 1) / 2f));
                canvas.drawLine(getBounds().left, getBounds().top,
                        getBounds().right, getBounds().top, line);
            }
            @Override public void setAlpha(int alpha) { }
            @Override public void setColorFilter(android.graphics.ColorFilter filter) { }
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        });
        stats.setVisibility(View.GONE);
        LinearLayout.LayoutParams statsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statsParams.topMargin = dp(card, 4);
        detailsBody.addView(stats, statsParams);
        ScrollView details = new ScrollView(card.getContext());
        details.setId(R.id.browse_card_details);
        details.setFocusable(false);
        details.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        details.setVerticalScrollBarEnabled(false);
        details.addView(detailsBody);
        details.setVisibility(View.GONE);
        card.addView(details);
        if (Build.VERSION.SDK_INT >= 21) {
            roundView(card, 13);
            roundView(card.findViewById(R.id.main_image_wrapper), 10);
        }
        updateCardBackgroundColor(card, false);
        return holder;
    }

    @android.annotation.TargetApi(21)
    private void roundView(View image, int radius) {
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(view, radius));
            }
        });
        image.setClipToOutline(true);
    }

    @Override
    protected void updateCardBackgroundColor(ComplexImageCardView view, boolean selected) {
        view.setInfoAreaBackgroundColor(Color.TRANSPARENT);
        if (view.getBackground() instanceof BrowseBackdrop.Frost) {
            ((BrowseBackdrop.Frost) view.getBackground()).setSelected(selected);
        } else {
            view.setBackground(new BrowseBackdrop.Frost(view, selected));
        }
        view.setForeground(null);
        View info = view.findViewById(R.id.info_field);
        if (info != null) {
            info.setBackgroundColor(Color.TRANSPARENT);
        }
        TextView title = view.findViewById(R.id.title_text);
        if (title != null) {
            title.setTextColor(Color.rgb(241, 241, 241));
            ((BrowseFadingTitleView) title).setExpanded(selected);
        }
        TextView content = view.findViewById(R.id.content_text);
        if (content != null) {
            content.setTextColor(0xffd7ced6);
            content.setSingleLine(false);
            content.setMinLines(1);
            content.setMaxLines(Integer.MAX_VALUE);
            content.setEllipsize(null);
        }
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, Object item) {
        super.onBindViewHolder(holder, item);
        Video video = (Video) item;
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        bindText(card, video);
    }

    void bindText(ComplexImageCardView card, Video video) {
        card.setTag(R.id.browse_card_video, video);
        card.setTitleText(video.getTitleFull());
        // Do not use getAuthor(): it heuristically splits localized combined subtitles.
        String author = video.author != null ? video.author
                : video.mediaItem != null ? video.mediaItem.getAuthor() : null;
        card.setContentText(author);
        TextView stats = card.findViewById(R.id.browse_card_stats);
        stats.setText(video.browseMetadata != null ? video.browseMetadata
                : video.mediaItem != null ? video.mediaItem.getBrowseMetadata() : null);
        updateCardBackgroundColor(card, card.isSelected());
        updateSideDetails(card, card.isSelected());
    }

    private void updateSideDetails(ComplexImageCardView card, boolean selected) {
        View details = card.findViewById(R.id.browse_card_details);
        if (details == null) {
            return;
        }
        TextView author = card.findViewById(R.id.content_text);
        TextView stats = card.findViewById(R.id.browse_card_stats);
        ImageView avatar = card.findViewById(R.id.browse_card_avatar);
        boolean hasAuthor = selected && !TextUtils.isEmpty(author.getText());
        boolean hasStats = selected && !TextUtils.isEmpty(stats.getText());
        author.setVisibility(hasAuthor ? View.VISIBLE : View.GONE);
        card.findViewById(R.id.browse_card_uploader).setVisibility(hasAuthor ? View.VISIBLE : View.GONE);
        stats.setVisibility(hasStats ? View.VISIBLE : View.GONE);
        details.setVisibility(hasAuthor || hasStats ? View.VISIBLE : View.GONE);
        ((ScrollView) details).scrollTo(0, 0);
        BrowseChannelAvatars.instance().clear(avatar);
        Video video = (Video) card.getTag(R.id.browse_card_video);
        if (hasAuthor && video != null) {
            BrowseChannelAvatars.instance().bind(avatar, video.channelId,
                    video.authorImageUrl != null ? video.authorImageUrl
                            : video.mediaItem != null ? video.mediaItem.getAuthorImageUrl() : null,
                    video.videoId);
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder holder) {
        holder.view.setTag(R.id.browse_card_video, null);
        super.onUnbindViewHolder(holder);
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        BrowseChannelAvatars.instance().clear(card.findViewById(R.id.browse_card_avatar));
        card.setTitleText(null);
        card.setContentText(null);
        card.findViewById(R.id.content_text).setVisibility(View.GONE);
        card.findViewById(R.id.browse_card_uploader).setVisibility(View.GONE);
        TextView stats = card.findViewById(R.id.browse_card_stats);
        stats.setText(null);
        stats.setVisibility(View.GONE);
        card.findViewById(R.id.browse_card_details).setVisibility(View.GONE);
    }

    protected boolean onCardKeyEvent(ComplexImageCardView card, KeyEvent event) {
        BrowseCardNavigation navigation = (BrowseCardNavigation) card.getTag(R.id.browse_card_navigation);
        return navigation != null && navigation.onKey(card, event.getKeyCode(), event);
    }

    @Override
    protected boolean isCardMultilineTitleEnabled(Context context) {
        return false;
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
