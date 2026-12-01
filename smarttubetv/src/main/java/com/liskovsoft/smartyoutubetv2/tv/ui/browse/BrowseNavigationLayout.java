package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    private final ScrollView mDock;
    private final BrowseBackdrop mBackdrop;
    private final Map<BrowseNavigationModel.Item, LinearLayout> mRows =
            new EnumMap<>(BrowseNavigationModel.Item.class);
    private final ViewTreeObserver.OnGlobalFocusChangeListener mFocusListener = this::onGlobalFocusChanged;
    private boolean mAvailable = true;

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
        mBackdrop = new BrowseBackdrop(getResources());
        setBackground(mBackdrop.wallpaper(this));
        content.setBackgroundColor(Color.TRANSPARENT);
        setClipChildren(false);
        LayoutParams contentParams = new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        contentParams.setMarginStart(dp(64));
        addView(content, contentParams);
        mRail = new LinearLayout(context);
        mRail.setOrientation(LinearLayout.VERTICAL);
        mRail.setPadding(dp(6), dp(6), dp(6), dp(6));
        mDock = new ScrollView(context);
        mDock.setFocusable(false);
        mDock.setVerticalScrollBarEnabled(false);
        GradientDrawable dockBackground = new GradientDrawable();
        dockBackground.setColor(0xd9202126);
        dockBackground.setCornerRadius(dp(24));
        mDock.setBackground(dockBackground);
        mDock.addView(mRail, new ScrollView.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        if (Build.VERSION.SDK_INT >= 21) {
            mDock.setElevation(dp(8));
        }
        LayoutParams dockParams = new LayoutParams(dp(46), LayoutParams.WRAP_CONTENT,
                Gravity.START | Gravity.CENTER_VERTICAL);
        dockParams.setMarginStart(dp(14));
        dockParams.topMargin = dp(8);
        dockParams.bottomMargin = dp(8);
        addView(mDock, dockParams);
        for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
            addRow(item);
        }
        refresh();
    }

    BrowseBackdrop backdrop() {
        return mBackdrop;
    }

    private final ViewTreeObserver.OnPreDrawListener mBackdropListener = () -> {
        applyBrowseFonts();
        BrowseBackdrop.refresh(this);
        return true;
    };

    private void applyBrowseFonts() {
        BrowseFonts.applySectionHeaders(mContent);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int dockTop = Math.min(Math.round(getWidth() * .13f),
                Math.max(dp(8), getHeight() - mDock.getHeight() - dp(8)));
        mDock.offsetTopAndBottom(dockTop - mDock.getTop());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(mFocusListener);
        getViewTreeObserver().addOnPreDrawListener(mBackdropListener);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusListener);
        getViewTreeObserver().removeOnPreDrawListener(mBackdropListener);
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
            case HISTORY: return R.string.header_history;
            case PLAYLISTS: return R.string.header_playlists;
            case SETTINGS: return R.string.header_settings;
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
        row.setPaddingRelative(dp(8), 0, dp(8), 0);
        ImageView image = new ImageView(getContext());
        image.setImageDrawable(new BrowseIcon(item));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(image, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView text = new TextView(getContext());
        text.setText(label(item));
        text.setTypeface(BrowseFonts.regular(getContext()));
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
            mListener.onOpen(item);
        });
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        rowParams.topMargin = item == BrowseNavigationModel.Item.SEARCH ? 0 : dp(5);
        mRail.addView(row, rowParams);
    }

    public void refresh() {
        LayoutParams railParams = (LayoutParams) mDock.getLayoutParams();
        railParams.width = dp(mModel.isRailFocused() ? 224 : 46);
        mDock.setLayoutParams(railParams);
        for (Map.Entry<BrowseNavigationModel.Item, LinearLayout> entry : mRows.entrySet()) {
            BrowseNavigationModel.Item item = entry.getKey();
            LinearLayout row = entry.getValue();
            row.setVisibility(mModel.railItems().contains(item) ? VISIBLE : GONE);
            row.getChildAt(1).setVisibility(mModel.isRailFocused() ? VISIBLE : GONE);
            boolean selected = item == mModel.selected();
            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(dp(24));
            background.setColor(selected ? row.hasFocus() ? 0xffdddddd : 0xfff6f6f6
                    : row.hasFocus() ? 0x26ffffff : Color.TRANSPARENT);
            row.setBackground(background);
            int foreground = selected ? 0xff111111 : 0xfff6f6f6;
            ((BrowseIcon) ((ImageView) row.getChildAt(0)).getDrawable()).setColor(foreground);
            ((TextView) row.getChildAt(1)).setTextColor(foreground);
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
        mDock.setVisibility(available ? VISIBLE : GONE);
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
        if (!mAvailable || event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }
        View focused = findFocus();
        if (isInside(focused, mRail)) {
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
            // Let scrolling grids materialize off-screen items before considering the sidebar.
            View next = focused.focusSearch(View.FOCUS_LEFT);
            if (next != null && isInside(next, boundary)) {
                if (next != focused) {
                    next.requestFocus(View.FOCUS_LEFT);
                }
                return true;
            }
            openNavigation();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
