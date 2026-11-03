package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.leanback.widget.SearchOrbView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse.NavigateTitleView;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class BrowseHeaderTest {
    private Activity activity() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        activity.setTheme(R.style.App_Theme_Leanback_Browse);
        return activity;
    }

    @Test
    public void scopedHeaderMovesExistingAccountAndClockWithoutReplacingCallbacks() {
        Activity activity = activity();
        NavigateTitleView header = new NavigateTitleView(activity);
        SearchOrbView account = header.findViewById(R.id.account_orb);
        DateTimeView clock = header.findViewById(R.id.global_time);
        DateTimeView date = header.findViewById(R.id.global_date);
        AtomicInteger clicked = new AtomicInteger();
        account.setOnOrbClickedListener(view -> clicked.incrementAndGet());
        clock.showDate(false);
        date.showTime(false);
        date.showDate(true);
        clock.setVisibility(View.VISIBLE);
        date.setVisibility(View.VISIBLE);
        String expectedClock = clock.getText().toString();
        String expectedDate = date.getText().toString();
        account.setVisibility(View.VISIBLE);
        header.enableBrowseStyle();
        header.setOnSearchClickedListener(view -> fail("Hidden top search must not route"));
        header.setBadgeDrawable(new ColorDrawable(0xffff0000));
        header.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        header.layout(0, 0, 960, 100);
        assertEquals(View.GONE, header.findViewById(R.id.title_orb).getVisibility());
        assertFalse(header.findViewById(R.id.title_orb).isFocusable());
        assertEquals(View.GONE, header.findViewById(R.id.title_badge).getVisibility());
        assertSame(account, header.findViewById(R.id.account_orb));
        assertSame(clock, header.findViewById(R.id.global_time));
        LinearLayout controls = (LinearLayout) account.getParent();
        assertSame(clock.getParent(), controls.getChildAt(0));
        assertTrue(controls.getLeft() > 480);
        assertTrue(account.performClick());
        assertEquals(1, clicked.get());
        assertEquals(expectedClock, clock.getText().toString());
        assertEquals(expectedDate, date.getText().toString());
        assertEquals(BrowseFonts.bold(activity), clock.getTypeface());
        assertEquals(BrowseFonts.medium(activity), date.getTypeface());
        NavigateTitleView unrelated = new NavigateTitleView(activity);
        unrelated.setOnSearchClickedListener(view -> {});
        assertEquals(View.VISIBLE, unrelated.findViewById(R.id.title_orb).getVisibility());
    }

    @Test
    public void compatibleStaticFontsHaveRealNormalWidthTablesAndWeights() throws Exception {
        Activity activity = activity();
        String[] names = {"Regular", "Medium", "Semibold", "Bold"};
        int[] weights = {400, 500, 600, 700};
        int[] recommendedAdvances = {13793, 13827, 13842, 13855};
        for (int font = 0; font < names.length; font++) {
            byte[] bytes;
            try (java.io.InputStream stream = activity.getAssets().open(
                    "browse-fonts/Roboto-" + names[font] + ".ttf")) {
                java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int count;
                while ((count = stream.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
                bytes = output.toByteArray();
            }
            java.nio.ByteBuffer data = java.nio.ByteBuffer.wrap(bytes);
            assertEquals(0x00010000, data.getInt());
            int tables = data.getShort() & 0xffff;
            boolean outlines = false;
            boolean metrics = false;
            int metricsOffset = 0;
            for (int i = 0; i < tables; i++) {
                int index = 12 + i * 16;
                int tag = data.getInt(index);
                int offset = data.getInt(index + 8);
                assertNotEquals("Variable font would break older Android", 0x66766172, tag);
                if (tag == 0x4f532f32) {
                    assertEquals(weights[font], data.getShort(offset + 4) & 0xffff);
                    assertEquals(5, data.getShort(offset + 6) & 0xffff);
                }
                outlines |= tag == 0x676c7966;
                metrics |= tag == 0x686d7478 && data.getInt(index + 12) > 1000;
                if (tag == 0x686d7478) {
                    metricsOffset = offset;
                }
                if (tag == 0x68656164) {
                    assertEquals(2048, data.getShort(offset + 18) & 0xffff);
                }
            }
            assertTrue(outlines);
            assertTrue(metrics);
            int advance = 0;
            // Glyph IDs from the approved Roboto cmap for "Recommended".
            for (int glyph : new int[]{54, 73, 71, 83, 81, 81, 73, 82, 72, 73, 72}) {
                advance += data.getShort(metricsOffset + glyph * 4) & 0xffff;
            }
            assertEquals("Actual normal-width glyph advances, not a system-family alias",
                    recommendedAdvances[font], advance);
        }
        TextView section = new TextView(activity);
        section.setId(R.id.row_header);
        BrowseFonts.applySectionHeaders(section);
        assertEquals(BrowseFonts.semibold(activity), section.getTypeface());
        assertEquals(0xffaaaaaa, section.getCurrentTextColor());
    }

    @Test
    public void brandIsOneCombinedOfficialImageNotTypesetText() {
        NavigateTitleView header = new NavigateTitleView(activity());
        header.enableBrowseStyle();
        android.view.ViewGroup brand = (android.view.ViewGroup) header.findViewWithTag("browse_brand");
        assertNotNull(brand);
        assertEquals(1, brand.getChildCount());
        assertTrue(brand.getChildAt(0) instanceof android.widget.ImageView);
        android.graphics.drawable.Drawable logo = ((android.widget.ImageView) brand.getChildAt(0)).getDrawable();
        assertEquals(1705f / 573, (float) logo.getIntrinsicWidth() / logo.getIntrinsicHeight(), .001f);
        android.graphics.drawable.BitmapDrawable bitmap = (android.graphics.drawable.BitmapDrawable) logo;
        assertTrue("The official high-resolution source must remain intact", bitmap.getBitmap().getWidth() >= 1705);
        assertTrue("Downscaling must use filtering rather than jagged nearest-neighbour sampling",
                bitmap.getPaint().isFilterBitmap());
        assertTrue("Artwork edges must be antialiased", bitmap.getPaint().isAntiAlias());
        assertEquals("YouTube — unofficial SmartTube client", brand.getContentDescription());
    }
}
