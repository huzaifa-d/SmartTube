package com.liskovsoft.smartyoutubetv2.common.exoplayer.other;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.style.BackgroundColorSpan;
import android.util.TypedValue;
import android.view.View;

import com.google.android.exoplayer2.text.CaptionStyleCompat;
import com.google.android.exoplayer2.text.Cue;
import com.google.android.exoplayer2.ui.SubtitleView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class SubtitleManagerTest {
    @Test
    @Config(sdk = 17)
    public void multilineCaptionsUseOneConnectedRoundedWindow() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SubtitleView view = new SubtitleView(activity);
        new SubtitleManager(view);
        CaptionStyleCompat style = ReflectionHelpers.getField(view, "style");
        assertEquals(Color.WHITE, style.foregroundColor);
        assertEquals(Color.TRANSPARENT, style.backgroundColor);
        assertEquals(0x99000000, style.windowColor);
        assertNotNull(style.typeface);
        float expected = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 21,
                activity.getResources().getDisplayMetrics());
        assertEquals(expected, (float) ReflectionHelpers.getField(view, "textSize"), .01f);
        view.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(450, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 800, 450);
        for (String text : new String[]{"One line", "First line\nSecond line",
                "First line\nA longer second line\nThird line"}) {
            view.setCues(Collections.singletonList(new Cue(text)));
            RecordingCanvas canvas = new RecordingCanvas();
            view.dispatchDraw(canvas);
            assertEquals(1, canvas.boxes.size());
            assertEquals(153, canvas.alpha);
            List<?> painters = ReflectionHelpers.getField(view, "painters");
            StaticLayout layout = ReflectionHelpers.getField(painters.get(0), "textLayout");
            assertTrue(canvas.boxes.get(0).height() >= layout.getHeight());
            assertTrue(canvas.boxes.get(0).width() >= layout.getWidth());
            if (layout.getText() instanceof Spanned) {
                assertEquals(0, ((Spanned) layout.getText()).getSpans(0, layout.getText().length(),
                        BackgroundColorSpan.class).length);
            }
        }
        PlayerData data = PlayerData.instance(activity);
        data.setSubtitleStyle(data.getSubtitleStyles().get(0));
        RecordingCanvas legacy = new RecordingCanvas();
        view.dispatchDraw(legacy);
        assertTrue("Legacy styles must not retain the connected window", legacy.boxes.isEmpty());
    }

    @Test
    public void subtitleScaleAdjustsTheNew21SpBaseWithoutChangingItsAppearance() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SubtitleView view = new SubtitleView(activity);
        new SubtitleManager(view);
        PlayerData data = PlayerData.instance(activity);
        data.setSubtitleStyle(data.getSubtitleStyles().get(data.getSubtitleStyles().size() - 1));
        data.setSubtitleScale(1.5f);
        CaptionStyleCompat style = ReflectionHelpers.getField(view, "style");
        assertEquals(Color.WHITE, style.foregroundColor);
        assertEquals(Color.TRANSPARENT, style.backgroundColor);
        assertEquals(0x99000000, style.windowColor);
        assertNotEquals(android.graphics.Typeface.DEFAULT_BOLD, style.typeface);
        float expected = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 21,
                activity.getResources().getDisplayMetrics()) * 1.5f;
        assertEquals(expected, (float) ReflectionHelpers.getField(view, "textSize"), .01f);
    }

    private static final class RecordingCanvas extends Canvas {
        final List<RectF> boxes = new ArrayList<>();
        int alpha;

        @Override
        public void drawRoundRect(RectF rect, float rx, float ry, Paint paint) {
            assertTrue(rx > 0 && ry > 0);
            boxes.add(new RectF(rect));
            alpha = Color.alpha(paint.getColor());
        }
    }
}
