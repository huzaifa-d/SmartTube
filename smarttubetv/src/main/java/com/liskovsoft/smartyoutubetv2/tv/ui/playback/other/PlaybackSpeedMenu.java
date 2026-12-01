package com.liskovsoft.smartyoutubetv2.tv.ui.playback.other;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.utils.NavigationSound;

public final class PlaybackSpeedMenu {
    public interface Listener {
        void onSpeedSelected(float speed);
    }

    private PopupWindow mWindow;

    public void show(View anchor, Listener listener) {
        dismiss();
        Context context = anchor.getContext();
        float density = context.getResources().getDisplayMetrics().density;
        int padding = Math.round(12 * density);
        LinearLayout menu = new LinearLayout(context) {
            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_BACK
                        || event.getKeyCode() == KeyEvent.KEYCODE_ESCAPE) {
                    if (event.getAction() == KeyEvent.ACTION_UP) {
                        dismiss();
                    }
                    return true;
                }
                return NavigationSound.instance(getContext()).dispatch(
                        getRootView(), event, super::dispatchKeyEvent);
            }
        };
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(padding, padding, padding, padding);
        ImageView heading = new ImageView(context);
        heading.setImageResource(R.drawable.action_video_speed);
        heading.setContentDescription(context.getString(R.string.video_speed));
        heading.setPadding(padding, 0, padding, padding);
        heading.setScaleType(ImageView.ScaleType.FIT_CENTER);
        menu.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(40 * density)));
        TextView initial = null;
        for (float speed : new float[]{1f, 1.2f, 1.5f, 1.7f, 2f, 2.2f}) {
            TextView option = new TextView(context);
            option.setText((speed == (int) speed
                    ? String.valueOf((int) speed) : String.valueOf(speed)) + "x");
            option.setTextColor(new android.content.res.ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_focused}, new int[]{}},
                    new int[]{0xff15151d, Color.WHITE}));
            option.setTextSize(18);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setPadding(padding, 0, padding, 0);
            option.setFocusable(true);
            option.setClickable(true);
            StateListDrawable background = new StateListDrawable();
            background.addState(new int[]{android.R.attr.state_focused}, background(0xfff1edf4, density));
            background.addState(new int[]{}, background(Color.TRANSPARENT, density));
            option.setBackground(background);
            menu.addView(option, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(48 * density)));
            option.setOnClickListener(view -> {
                listener.onSpeedSelected(speed);
                dismiss();
            });
            if (speed == 1.5f) {
                initial = option;
            }
        }
        mWindow = new PopupWindow(menu, Math.round(156 * density),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        mWindow.setBackgroundDrawable(background(0xf215151d, density));
        mWindow.setOutsideTouchable(true);
        mWindow.showAtLocation(anchor, Gravity.END | Gravity.CENTER_VERTICAL, padding, 0);
        initial.requestFocus();
        listener.onSpeedSelected(1.5f);
    }

    public void dismiss() {
        if (mWindow != null) {
            mWindow.dismiss();
            mWindow = null;
        }
    }

    private GradientDrawable background(int color, float density) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(10 * density);
        return drawable;
    }
}
