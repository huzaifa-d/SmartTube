package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Static instances of the approved OFL Roboto asset also work before API 26. */
public final class BrowseFonts {
    private static Typeface sRegular;
    private static Typeface sMedium;
    private static Typeface sBold;
    private static Typeface sSemibold;

    private BrowseFonts() { }

    public static synchronized Typeface regular(Context context) {
        if (sRegular == null) {
            sRegular = Typeface.createFromAsset(context.getAssets(), "browse-fonts/Roboto-Regular.ttf");
        }
        return sRegular;
    }

    public static synchronized Typeface medium(Context context) {
        if (sMedium == null) {
            sMedium = Typeface.createFromAsset(context.getAssets(), "browse-fonts/Roboto-Medium.ttf");
        }
        return sMedium;
    }

    public static synchronized Typeface bold(Context context) {
        if (sBold == null) {
            sBold = Typeface.createFromAsset(context.getAssets(), "browse-fonts/Roboto-Bold.ttf");
        }
        return sBold;
    }

    public static synchronized Typeface semibold(Context context) {
        if (sSemibold == null) {
            sSemibold = Typeface.createFromAsset(context.getAssets(), "browse-fonts/Roboto-Semibold.ttf");
        }
        return sSemibold;
    }

    public static void applySectionHeaders(View view) {
        if (view.getId() == R.id.row_header && view instanceof TextView) {
            ((TextView) view).setTypeface(semibold(view.getContext()));
            ((TextView) view).setTextColor(0xffaaaaaa);
            view.setAlpha(1f);
            if (view.getParent() instanceof View) {
                ((View) view.getParent()).setAlpha(1f);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applySectionHeaders(group.getChildAt(i));
            }
        }
    }
}
