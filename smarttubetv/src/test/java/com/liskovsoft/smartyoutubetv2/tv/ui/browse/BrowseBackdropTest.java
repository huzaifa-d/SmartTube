package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowLinearGradient;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class BrowseBackdropTest {
    private BrowseNavigationLayout root(Activity activity, FrameLayout content) {
        BrowseNavigationLayout root = new BrowseNavigationLayout(
                activity, content, new BrowseNavigationModel(), item -> {});
        root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 960, 540);
        return root;
    }

    @Test
    public void packagedPairIsBoundedAndSharedAcrossCards() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        BrowseNavigationLayout root = root(activity, content);
        Bitmap original = ReflectionHelpers.getField(root.backdrop(), "mWallpaper");
        Bitmap blurred = ReflectionHelpers.getField(root.backdrop(), "mBlurred");
        assertEquals(960, original.getWidth());
        assertEquals(540, original.getHeight());
        assertEquals(960, blurred.getWidth());
        assertEquals(540, blurred.getHeight());
        assertEquals(4_147_200, original.getByteCount() + blurred.getByteCount());
        for (int i = 0; i < 2; i++) {
            View card = card(activity, content);
            PixelCanvas canvas = canvasFor(card, root, 350, 250);
            card.getBackground().draw(canvas);
            assertSame(root.backdrop(), ReflectionHelpers.getField(card.getBackground(), "mSource"));
            BitmapShader shader = ReflectionHelpers.getField(card.getBackground(), "mShader");
            assertSame(blurred, ReflectionHelpers.getField(shader, "mBitmap"));
        }
    }

    @Test
    public void actualDrawCallsCompositeThirtyPercentWallpaperAndFiftyPercentFrost() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        BrowseNavigationLayout root = root(activity, content);
        Bitmap original = ReflectionHelpers.getField(root.backdrop(), "mWallpaper");
        Bitmap blurred = ReflectionHelpers.getField(root.backdrop(), "mBlurred");
        PixelCanvas wallpaper = new PixelCanvas(350, 250, new Matrix());
        root.getBackground().draw(wallpaper);
        assertColorNear(over(original.getPixel(350, 250), Color.BLACK, 77), wallpaper.color, 1);
        View card = card(activity, content);
        PixelCanvas normal = canvasFor(card, root, 350, 250);
        card.getBackground().draw(normal);
        int expectedImage = over(blurred.getPixel(350, 250), Color.BLACK, 77);
        assertColorNear(expectedImage, normal.imageColor, 1);
        int expectedNormal = over(Color.rgb(20, 13, 21), expectedImage, 133);
        // The original reference uses a diagonal white-to-clear sheen.
        assertColorNear(over(Color.WHITE, expectedNormal, normal.sheenAlpha), normal.color, 2);
        ((BrowseBackdrop.Frost) card.getBackground()).setSelected(true);
        PixelCanvas selected = canvasFor(card, root, 350, 250);
        card.getBackground().draw(selected);
        int expectedSelected = over(Color.rgb(20, 13, 21), expectedImage, 153);
        assertColorNear(over(Color.WHITE, expectedSelected, selected.sheenAlpha), selected.color, 2);
        assertNotEquals(normal.color, selected.color);
    }

    @Test
    public void samplingRemainsScreenAlignedThroughScrollAndFocusTransforms() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        BrowseNavigationLayout root = root(activity, content);
        View card = card(activity, content);
        PixelCanvas before = canvasFor(card, root, 350, 250);
        card.getBackground().draw(before);
        content.scrollTo(37, 19);
        content.setScaleX(.94f);
        content.setScaleY(.94f);
        content.setTranslationX(9);
        card.setScaleX(1.1f);
        card.setScaleY(1.1f);
        card.setTranslationY(23);
        BrowseBackdrop.refresh(root);
        PixelCanvas after = canvasFor(card, root, 350, 250);
        card.getBackground().draw(after);
        assertColorNear(before.imageColor, after.imageColor, 1);
        Bitmap blurred = ReflectionHelpers.getField(root.backdrop(), "mBlurred");
        assertColorNear(over(blurred.getPixel(350, 250), Color.BLACK, 77), after.imageColor, 1);
    }

    @Test
    public void centreCropMatchesBackdropAfterRootResize() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        BrowseNavigationLayout root = root(activity, content);
        root.measure(View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 640, 540);
        View card = card(activity, content);
        PixelCanvas wallpaper = new PixelCanvas(350, 250, new Matrix());
        root.getBackground().draw(wallpaper);
        Bitmap original = ReflectionHelpers.getField(root.backdrop(), "mWallpaper");
        assertColorNear(over(original.getPixel(510, 250), Color.BLACK, 77), wallpaper.color, 1);
        PixelCanvas frost = canvasFor(card, root, 350, 250);
        card.getBackground().draw(frost);
        Bitmap blurred = ReflectionHelpers.getField(root.backdrop(), "mBlurred");
        assertColorNear(over(blurred.getPixel(510, 250), Color.BLACK, 77), frost.imageColor, 1);
    }

    @Test
    public void roundedFrostDoesNotPaintOutsideTheCard() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        BrowseNavigationLayout root = root(activity, content);
        View card = card(activity, content);
        Matrix transform = new Matrix();
        assertTrue(BrowseBackdrop.toAncestor(card, root, transform));
        float[] corner = {0, 0};
        transform.mapPoints(corner);
        PixelCanvas canvas = new PixelCanvas(corner[0], corner[1], transform);
        card.getBackground().draw(canvas);
        assertEquals(Color.TRANSPARENT, canvas.color);
    }

    private View card(Activity activity, FrameLayout content) {
        View card = new View(activity);
        content.addView(card, new FrameLayout.LayoutParams(600, 440));
        card.layout(80, 40, 680, 480);
        card.setBackground(new BrowseBackdrop.Frost(card, false));
        card.getBackground().setBounds(0, 0, 600, 440);
        return card;
    }

    private PixelCanvas canvasFor(View card, View root, float x, float y) {
        Matrix world = new Matrix();
        assertTrue(BrowseBackdrop.toAncestor(card, root, world));
        return new PixelCanvas(x, y, world);
    }

    private static int over(int foreground, int background, int alpha) {
        return Color.rgb((Color.red(foreground) * alpha + Color.red(background) * (255 - alpha) + 127) / 255,
                (Color.green(foreground) * alpha + Color.green(background) * (255 - alpha) + 127) / 255,
                (Color.blue(foreground) * alpha + Color.blue(background) * (255 - alpha) + 127) / 255);
    }

    private static void assertColorNear(int expected, int actual, int tolerance) {
        assertEquals("red", Color.red(expected), Color.red(actual), tolerance);
        assertEquals("green", Color.green(expected), Color.green(actual), tolerance);
        assertEquals("blue", Color.blue(expected), Color.blue(actual), tolerance);
    }

    /**
     * Robolectric 4.6 records Canvas operations but does not rasterize shaders.
     * Evaluate actual production draw calls at a screen pixel, including transforms,
     * rounded coverage, bitmap sampling, alpha blending and the real gradient paint.
     */
    private static final class PixelCanvas extends Canvas {
        private final float[] local;
        int color = Color.TRANSPARENT;
        int imageColor;
        int sheenAlpha;

        PixelCanvas(float x, float y, Matrix world) {
            Matrix inverse = new Matrix();
            assertTrue(world.invert(inverse));
            local = new float[]{x, y};
            inverse.mapPoints(local);
        }

        @Override
        public void drawColor(int value) {
            color = over(value, color, Color.alpha(value));
        }

        @Override
        public void drawBitmap(Bitmap bitmap, Rect src, RectF dst, Paint paint) {
            float x = (local[0] - dst.left) * bitmap.getWidth() / dst.width();
            float y = (local[1] - dst.top) * bitmap.getHeight() / dst.height();
            color = over(pixel(bitmap, x, y), color, paint.getAlpha());
            imageColor = color;
        }

        @Override
        public void drawRoundRect(RectF bounds, float rx, float ry, Paint paint) {
            if (!bounds.contains(local[0], local[1])) {
                return;
            }
            float cx = Math.max(bounds.left + rx, Math.min(bounds.right - rx, local[0]));
            float cy = Math.max(bounds.top + ry, Math.min(bounds.bottom - ry, local[1]));
            float dx = (local[0] - cx) / rx;
            float dy = (local[1] - cy) / ry;
            if (dx * dx + dy * dy > 1) {
                return;
            }
            Shader shader = paint.getShader();
            if (shader instanceof BitmapShader) {
                Bitmap bitmap = ReflectionHelpers.getField(shader, "mBitmap");
                Matrix matrix = new Matrix();
                shader.getLocalMatrix(matrix);
                Matrix inverse = new Matrix();
                assertTrue(matrix.invert(inverse));
                float[] point = local.clone();
                inverse.mapPoints(point);
                color = over(pixel(bitmap, point[0], point[1]), color, paint.getAlpha());
                imageColor = color;
            } else if (shader instanceof LinearGradient) {
                ShadowLinearGradient gradient = Shadow.extract(shader);
                float dxGradient = gradient.getX1() - gradient.getX0();
                float dyGradient = gradient.getY1() - gradient.getY0();
                float fraction = Math.max(0, Math.min(1,
                        ((local[0] - gradient.getX0()) * dxGradient
                                + (local[1] - gradient.getY0()) * dyGradient)
                                / (dxGradient * dxGradient + dyGradient * dyGradient)));
                sheenAlpha = Math.round(Color.alpha(gradient.getColor0()) * (1 - fraction)
                        + Color.alpha(gradient.getColor1()) * fraction);
                color = over(Color.WHITE, color, sheenAlpha);
            } else {
                // ShadowPaint 4.6 keeps setColor's alpha separate from getAlpha().
                color = over(paint.getColor(), color, Color.alpha(paint.getColor()));
            }
        }

        private int pixel(Bitmap bitmap, float x, float y) {
            return bitmap.getPixel(Math.max(0, Math.min(bitmap.getWidth() - 1, (int) (x + .001f))),
                    Math.max(0, Math.min(bitmap.getHeight() - 1, (int) (y + .001f))));
        }
    }
}
