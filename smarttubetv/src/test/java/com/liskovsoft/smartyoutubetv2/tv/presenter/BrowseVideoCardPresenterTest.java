package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Pair;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Constructor;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class BrowseVideoCardPresenterTest {
    private Activity activity() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        activity.setTheme(R.style.App_Theme_Leanback_Browse);
        // The API 17 inflater does not make Leanback's package-private constructor accessible.
        activity.getLayoutInflater().setFactory2(new LayoutInflater.Factory2() {
            @Override
            public View onCreateView(View parent, String name, Context context, AttributeSet attrs) {
                return onCreateView(name, context, attrs);
            }

            @Override
            public View onCreateView(String name, Context context, AttributeSet attrs) {
                if (!"androidx.leanback.widget.NonOverlappingRelativeLayout".equals(name)) {
                    return null;
                }
                try {
                    Constructor<?> constructor = Class.forName(name)
                            .getConstructor(Context.class, AttributeSet.class);
                    constructor.setAccessible(true);
                    return (View) constructor.newInstance(context, attrs);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError("Cannot inflate Leanback card container", e);
                }
            }
        });
        return activity;
    }

    @Test
    public void browseCardUsesTwoNormalWidthTitleLines() {
        Activity activity = activity();
        View card = new BrowseVideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        TextView title = card.findViewById(R.id.title_text);
        TextView subtitle = card.findViewById(R.id.content_text);
        assertEquals(2, title.getMaxLines());
        assertEquals(1, subtitle.getMaxLines());
        assertEquals(Typeface.create("sans-serif-medium", Typeface.NORMAL), title.getTypeface());
        assertEquals(Typeface.create("sans-serif", Typeface.NORMAL), subtitle.getTypeface());
        assertNotEquals(title.getCurrentTextColor(), subtitle.getCurrentTextColor());
        card.setSelected(true);
        assertNotEquals(title.getCurrentTextColor(), subtitle.getCurrentTextColor());
    }

    @Test
    public void defaultPresenterKeepsItsOwnAppearance() {
        Activity activity = activity();
        View defaultCard = new VideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        View browseCard = new BrowseVideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        TextView defaultTitle = defaultCard.findViewById(R.id.title_text);
        TextView browseTitle = browseCard.findViewById(R.id.title_text);
        assertNotEquals(defaultTitle.getTypeface(), browseTitle.getTypeface());
    }

    @Test
    public void browseThumbnailKeepsWidthAndUsesSixteenByNine() {
        Activity activity = activity();
        Pair<Integer, Integer> original = new VideoCardPresenter().getCardDimensPx(activity);
        Pair<Integer, Integer> browse = new BrowseVideoCardPresenter().getCardDimensPx(activity);
        assertEquals(original.first, browse.first);
        assertEquals(Math.round(browse.first * 9f / 16f), (int) browse.second);
    }

    @Test
    public void focusOutlineIsDrawnAboveTheThumbnail() {
        Activity activity = activity();
        ComplexImageCardView card = (ComplexImageCardView) new BrowseVideoCardPresenter()
                .onCreateViewHolder(new FrameLayout(activity)).view;
        Drawable unfocused = card.getForeground();
        card.setSelected(true);
        assertTrue(card.getForeground() instanceof GradientDrawable);
        assertNotSame(card.getBackground(), card.getForeground());
        assertNotSame(unfocused, card.getForeground());
    }
}
