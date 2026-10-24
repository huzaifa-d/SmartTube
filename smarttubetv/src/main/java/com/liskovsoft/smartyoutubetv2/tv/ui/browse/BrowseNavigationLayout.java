package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.EnumMap;
import java.util.Map;

public final class BrowseNavigationLayout extends FrameLayout {
    public interface Listener {
        void onOpen(BrowseNavigationModel.Item item);
    }

    private final BrowseNavigationModel mModel;
    private final Listener mListener;
    private final View mContent;
    private final LinearLayout mRail;
    private final Map<BrowseNavigationModel.Item, LinearLayout> mRows =
            new EnumMap<>(BrowseNavigationModel.Item.class);
    private final ViewTreeObserver.OnGlobalFocusChangeListener mFocusListener = this::onGlobalFocusChanged;
    private boolean mAvailable = true;
    private boolean mConsumeBackUp;

    private void onGlobalFocusChanged(View oldFocus, View newFocus) {
        if (isInside(newFocus, mContent) && mModel.isRailFocused()) {
            mModel.setRailFocused(false);
            refresh();
        }
    }

    public BrowseNavigationLayout(Context context, View content,
            BrowseNavigationModel model, Listener listener) {
        super(context);
        mContent = content;
        mModel = model;
        mListener = listener;
        setBackgroundColor(Color.rgb(15, 15, 15));
        content.setBackgroundColor(Color.rgb(15, 15, 15));
        setClipChildren(false);
        LayoutParams contentParams = new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        contentParams.setMarginStart(dp(64));
        addView(content, contentParams);
        mRail = new LinearLayout(context);
        mRail.setOrientation(LinearLayout.VERTICAL);
        mRail.setPadding(dp(8), dp(24), dp(8), dp(16));
        mRail.setBackgroundColor(Color.rgb(15, 15, 15));
        if (Build.VERSION.SDK_INT >= 21) {
            mRail.setElevation(dp(8));
        }
        addView(mRail, new LayoutParams(dp(64), LayoutParams.MATCH_PARENT, Gravity.START));
        for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
            addRow(item);
        }
        refresh();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(mFocusListener);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusListener);
        super.onDetachedFromWindow();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int label(BrowseNavigationModel.Item item) {
        switch (item) {
            case SEARCH: return R.string.settings_search;
            case HOME: return R.string.header_home;
            case SUBSCRIPTIONS: return R.string.header_subscriptions;
            case YOU: return R.string.browse_you;
            case HISTORY: return R.string.header_history;
            case PLAYLISTS: return R.string.header_playlists;
            case WATCH_LATER: return R.string.browse_watch_later;
            case SETTINGS: return R.string.header_settings;
            default: throw new IllegalArgumentException("Unknown navigation item: " + item);
        }
    }

    private int icon(BrowseNavigationModel.Item item) {
        switch (item) {
            case SEARCH: return R.drawable.action_search;
            case HOME: return R.drawable.icon_home;
            case SUBSCRIPTIONS: return R.drawable.icon_subscriptions;
            case YOU: return R.drawable.browse_title_account;
            case HISTORY:
            case WATCH_LATER: return R.drawable.icon_history;
            case PLAYLISTS: return R.drawable.icon_playlist;
            case SETTINGS: return R.drawable.icon_settings;
            default: throw new IllegalArgumentException("Unknown navigation item: " + item);
        }
    }

    private void addRow(BrowseNavigationModel.Item item) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setTag(item);
        row.setContentDescription(getContext().getString(label(item)));
        row.setPadding(dp(item.isChild() ? 20 : 8), 0, dp(8), 0);
        ImageView image = new ImageView(getContext());
        image.setImageResource(icon(item));
        image.setColorFilter(Color.WHITE);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(image, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView text = new TextView(getContext());
        text.setText(label(item));
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextSize(15);
        text.setTextColor(Color.WHITE);
        text.setSingleLine(true);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        textParams.setMarginStart(dp(12));
        row.addView(text, textParams);
        mRows.put(item, row);
        row.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                mModel.setRailFocused(true);
                mModel.focus(item);
            }
            refresh();
        });
        row.setOnClickListener(view -> {
            if (!mAvailable) {
                return;
            }
            if (item == BrowseNavigationModel.Item.YOU) {
                mModel.toggleYou();
                BrowseNavigationModel.Item focus = mModel.focused();
                refresh();
                mRows.get(focus).requestFocus();
            } else {
                mListener.onOpen(item);
            }
        });
        mRail.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    }

    public void refresh() {
        LayoutParams railParams = (LayoutParams) mRail.getLayoutParams();
        railParams.width = dp(mModel.isRailFocused() ? 224 : 64);
        mRail.setLayoutParams(railParams);
        for (Map.Entry<BrowseNavigationModel.Item, LinearLayout> entry : mRows.entrySet()) {
            BrowseNavigationModel.Item item = entry.getKey();
            LinearLayout row = entry.getValue();
            row.setVisibility(mModel.railItems().contains(item) ? VISIBLE : GONE);
            row.getChildAt(1).setVisibility(mModel.isRailFocused() ? VISIBLE : GONE);
            boolean selected = item == mModel.selected()
                    || (item == BrowseNavigationModel.Item.YOU
                    && mModel.selected().isChild() && !mModel.isRailFocused());
            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(dp(24));
            background.setColor(row.hasFocus() ? Color.rgb(65, 65, 65)
                    : selected ? Color.rgb(40, 40, 40) : Color.TRANSPARENT);
            row.setBackground(background);
            row.setSelected(selected);
        }
    }

    public void openNavigation() {
        if (!mAvailable) {
            return;
        }
        mModel.setRailFocused(true);
        mModel.focus(mModel.selected());
        refresh();
        mRows.get(mModel.focused()).requestFocus();
    }

    public void closeNavigation() {
        View main = mContent.findViewById(R.id.scale_frame);
        if ((main != null ? main : mContent).requestFocus()) {
            mModel.setRailFocused(false);
            refresh();
        }
    }

    public void setNavigationAvailable(boolean available) {
        mAvailable = available;
        mRail.setVisibility(available ? VISIBLE : GONE);
        LayoutParams params = (LayoutParams) mContent.getLayoutParams();
        params.setMarginStart(available ? dp(64) : 0);
        mContent.setLayoutParams(params);
        if (!available) {
            mModel.setRailFocused(false);
        }
        refresh();
    }

    private boolean isInside(View view, View ancestor) {
        while (view != null) {
            if (view == ancestor) {
                return true;
            }
            view = view.getParent() instanceof View ? (View) view.getParent() : null;
        }
        return false;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.KEYCODE_BACK && mConsumeBackUp) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                mConsumeBackUp = false;
            }
            return true;
        }
        if (!mAvailable || event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }
        View focused = findFocus();
        if (isInside(focused, mRail)) {
            if (key == KeyEvent.KEYCODE_BACK && mModel.isYouExpanded()) {
                if (event.getRepeatCount() == 0) {
                    mModel.toggleYou();
                    BrowseNavigationModel.Item focus = mModel.focused();
                    refresh();
                    mRows.get(focus).requestFocus();
                }
                mConsumeBackUp = true;
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                closeNavigation();
                return true;
            }
        } else if (key == KeyEvent.KEYCODE_DPAD_LEFT && focused != null
                && mContent instanceof ViewGroup) {
            View main = mContent.findViewById(R.id.scale_frame);
            ViewGroup boundary = main instanceof ViewGroup ? (ViewGroup) main : (ViewGroup) mContent;
            if (!isInside(focused, boundary)) {
                return super.dispatchKeyEvent(event);
            }
            View next = FocusFinder.getInstance().findNextFocus(boundary, focused, View.FOCUS_LEFT);
            if (next == null || next == focused) {
                openNavigation();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
