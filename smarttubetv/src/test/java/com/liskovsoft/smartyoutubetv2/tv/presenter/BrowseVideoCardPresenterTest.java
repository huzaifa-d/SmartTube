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
import android.view.ViewGroup;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ListRowView;
import androidx.leanback.widget.VerticalGridView;
import android.widget.TextView;
import androidx.leanback.widget.Presenter;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.youtubeapi.common.models.items.VideoItem;
import com.liskovsoft.youtubeapi.common.models.V2.TileItem;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaItem;
import com.liskovsoft.youtubeapi.common.models.gen.ItemWrapper;
import com.liskovsoft.youtubeapi.common.models.impl.mediaitem.WrapperMediaItem;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFonts;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationLayout;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.HeaderItem;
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
    @Test
    @Config(sdk = 17, shadows = DrawingViewGroupShadow.class)
    public void shortsClippingKeepsPortraitThumbnailsAndTheirLoadedImageVisible() {
        Activity activity = activity();
        ShortsCardPresenter presenter = new ShortsCardPresenter();
        ComplexImageCardView card = (ComplexImageCardView) presenter
                .onCreateViewHolder(new FrameLayout(activity)).view;
        activity.setContentView(card);
        Pair<Integer, Integer> dimensions = presenter.getCardDimensPx(activity);
        card.setMainImageDimensions(dimensions.first, dimensions.second);
        java.util.concurrent.atomic.AtomicInteger draws = new java.util.concurrent.atomic.AtomicInteger();
        Drawable thumbnail = new android.graphics.drawable.ColorDrawable(android.graphics.Color.RED) {
            @Override public void draw(android.graphics.Canvas canvas) {
                draws.incrementAndGet();
                super.draw(canvas);
            }
        };
        new com.bumptech.glide.request.target.DrawableImageViewTarget(card.getMainImageView())
                .onResourceReady(thumbnail, null);
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        View image = card.findViewById(R.id.main_image_wrapper);
        assertTrue("Shorts must retain their portrait geometry", image.getHeight() > image.getWidth());
        java.util.concurrent.atomic.AtomicInteger clips = new java.util.concurrent.atomic.AtomicInteger();
        android.graphics.Canvas canvas = new android.graphics.Canvas(android.graphics.Bitmap.createBitmap(
                card.getWidth(), card.getHeight(), android.graphics.Bitmap.Config.ARGB_8888)) {
            @Override public boolean clipPath(android.graphics.Path path) {
                clips.incrementAndGet();
                return super.clipPath(path);
            }
        };
        card.draw(canvas);
        assertTrue("The Shorts thumbnail must use the rounded clipping path", clips.get() > 0);
        assertTrue("Rounding must not hide loaded artwork", draws.get() > 0);
    }

    @Test
    public void viewsAndRelativeDateHaveIndependentRowsAndOnlyCountsGainSpaces() {
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(activity));
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        Video video = new Video();
        video.author = "Channel \u2022 literal bullet";
        video.browseUploadDate = "4 years ago";
        for (String[] example : new String[][]{{"111M views", "111 M views"},
                {"1.2M vues", "1.2 M vues"}, {"11 M views", "11 M views"},
                {"123 views", "123 views"}}) {
            video.browseViewCount = example[0];
            presenter.bindText(card, video);
            card.setSelected(true);
            assertEquals(example[1], ((TextView) card.findViewById(R.id.browse_card_stats))
                    .getText().toString());
            assertEquals("4 years ago", ((TextView) card.findViewById(R.id.browse_card_upload_date))
                    .getText().toString());
            assertEquals(video.author, card.getContentText().toString());
        }
        presenter.onUnbindViewHolder(holder);
        assertEquals(View.GONE, card.findViewById(R.id.browse_card_upload_date).getVisibility());
    }

    @Test
    @Config(sdk = 17, shadows = DrawingViewGroupShadow.class)
    public void loadedThumbnailActuallyDrawsAfterBrowseMeasurementAndRecycling() {
        verifyLoadedThumbnail(true);
    }

    @Test
    @Config(sdk = 28)
    public void loadedThumbnailRemainsVisibleAfterBrowseMeasurementAndRecycling() {
        // Legacy Robolectric's API 28 Canvas has incompatible save/restore tracking.
        verifyLoadedThumbnail(false);
    }

    private void verifyLoadedThumbnail(boolean draw) {
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(activity));
        ComplexImageCardView card = (ComplexImageCardView) holder.view;
        activity.setContentView(card);
        for (boolean selected : new boolean[]{false, true, false}) {
            presenter.bindText(card, productionVideo());
            card.setSelected(selected);
            card.setMainImageDimensions(240, 135);
            java.util.concurrent.atomic.AtomicInteger draws = new java.util.concurrent.atomic.AtomicInteger();
            Drawable thumbnail = new android.graphics.drawable.ColorDrawable(android.graphics.Color.RED) {
                @Override public void draw(android.graphics.Canvas canvas) {
                    draws.incrementAndGet();
                    super.draw(canvas);
                }
            };
            new com.bumptech.glide.request.target.DrawableImageViewTarget(card.getMainImageView())
                    .onResourceReady(thumbnail, null);
            card.measure(0, 0);
            card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
            assertSame(thumbnail, card.getMainImageView().getDrawable());
            assertEquals("A loaded image must not stay INVISIBLE", View.VISIBLE,
                    card.getMainImageView().getVisibility());
            assertTrue(card.getMainImageView().getWidth() > 0);
            assertTrue(card.getMainImageView().getHeight() > 0);
            assertTrue(card.getMainImageView().isShown());
            if (draw) {
                card.draw(new android.graphics.Canvas(android.graphics.Bitmap.createBitmap(
                        card.getWidth(), card.getHeight(), android.graphics.Bitmap.Config.ARGB_8888)));
                assertTrue("The loaded thumbnail must reach the drawing pass", draws.get() > 0);
            }
            presenter.onUnbindViewHolder(holder);
        }
    }

    @Test
    public void selectedTitleSpansThumbnailAndSideDetailsOnTwoStableLines() {
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        ComplexImageCardView card = (ComplexImageCardView) presenter
                .onCreateViewHolder(new FrameLayout(activity)).view;
        Video video = new Video();
        video.title = repeatedText(8);
        video.author = "Space Notes";
        video.browseMetadata = "810K views - 3 days ago";
        presenter.bindText(card, video);
        card.setMainImageDimensions(240, 135);
        card.measure(0, 0);
        int normalWidth = card.getMeasuredWidth();
        int normalHeight = card.getMeasuredHeight();
        card.setSelected(true);
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        View image = card.findViewById(R.id.main_image_wrapper);
        View uploader = card.findViewById(R.id.browse_card_uploader);
        TextView title = card.findViewById(R.id.title_text);
        assertTrue("Selection must expand sideways", card.getWidth() > normalWidth);
        assertEquals("Titles must not grow the row", normalHeight, card.getHeight());
        android.graphics.Rect uploaderBounds = new android.graphics.Rect();
        uploader.getDrawingRect(uploaderBounds);
        card.offsetDescendantRectToMyCoords(uploader, uploaderBounds);
        assertTrue("Uploader belongs beside the thumbnail", uploaderBounds.left >= image.getRight());
        assertEquals(View.VISIBLE, uploader.getVisibility());
        assertTrue("Title must span both columns", title.getWidth() > image.getWidth());
        View info = card.findViewById(R.id.info_field);
        assertEquals("Title must use the entire selection's inner width",
                card.getWidth() - card.getPaddingLeft() - card.getPaddingRight()
                        - info.getPaddingLeft() - info.getPaddingRight(), title.getWidth());
        assertTrue(info.getTop() >= card.findViewById(R.id.browse_card_details).getBottom());
        assertEquals(2, title.getMaxLines());
        assertTrue("Long selected titles must wrap", title.getLineCount() >= 2);
        assertTrue(title.getHeight() >= title.getLineHeight() * 2);
        android.graphics.RectF fade = org.robolectric.util.ReflectionHelpers.getField(title, "mFadeBounds");
        assertFalse("Long selected titles must fade the second line", fade.isEmpty());
        assertNull(title.getEllipsize());
        card.setSelected(false);
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        assertEquals(1, title.getMaxLines());
        assertEquals(1, title.getLineCount());
        assertTrue("Unselected titles must not retain the multiline fade", fade.isEmpty());
        assertEquals(normalWidth, card.getMeasuredWidth());
        assertEquals(normalHeight, card.getMeasuredHeight());
    }

    @Test
    public void compactTitleFadesOnlyOverflowAndMirrorsTheFadeForRtl() {
        Activity activity = activity();
        ComplexImageCardView card = (ComplexImageCardView) new BrowseVideoCardPresenter()
                .onCreateViewHolder(new FrameLayout(activity)).view;
        card.setMainImageDimensions(240, 135);
        TextView title = card.findViewById(R.id.title_text);
        card.setTitleText("Short");
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        assertEquals(0f, (float) org.robolectric.util.ReflectionHelpers
                .callInstanceMethod(title, "getRightFadingEdgeStrength"), 0);
        card.setTitleText(repeatedText(20));
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        assertEquals(1f, (float) org.robolectric.util.ReflectionHelpers
                .callInstanceMethod(title, "getRightFadingEdgeStrength"), 0);
        assertEquals(0f, (float) org.robolectric.util.ReflectionHelpers
                .callInstanceMethod(title, "getLeftFadingEdgeStrength"), 0);
        title.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        assertEquals(1f, (float) org.robolectric.util.ReflectionHelpers
                .callInstanceMethod(title, "getLeftFadingEdgeStrength"), 0);
        assertEquals(0f, (float) org.robolectric.util.ReflectionHelpers
                .callInstanceMethod(title, "getRightFadingEdgeStrength"), 0);
        assertNull(title.getEllipsize());
    }

    @Test
    @Config(sdk = 17)
    public void selectedTitleFadesOnlyTheSecondLineWhenMoreTextIsHidden() {
        // API 28's legacy line-break stub omits final paragraphs without a trailing newline.
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        ComplexImageCardView card = (ComplexImageCardView) presenter
                .onCreateViewHolder(new FrameLayout(activity)).view;
        presenter.bindText(card, productionVideo());
        card.setMainImageDimensions(240, 135);
        card.setSelected(true);
        TextView title = card.findViewById(R.id.title_text);
        for (int direction : new int[]{View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL}) {
            title.setLayoutDirection(direction);
            for (String text : new String[]{"Short", "First line\nSecond line", repeatedText(20)}) {
                card.setTitleText(text);
                card.measure(0, 0);
                card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
                assertEquals(2, title.getMaxLines());
                assertFalse("A multiline title must wrap rather than scroll horizontally",
                        title.isHorizontalFadingEdgeEnabled());
                assertNull(title.getEllipsize());
                android.graphics.RectF fade = org.robolectric.util.ReflectionHelpers.getField(title, "mFadeBounds");
                if (!text.equals(repeatedText(20))) {
                    assertTrue("A title that fits must not fade: direction=" + direction
                            + ", text=" + text + ", lines=" + title.getLineCount()
                            + ", end=" + (title.getLineCount() > 1 ? title.getLayout().getLineEnd(1) : -1)
                            + ", width=" + title.getWidth() + ", lineWidth="
                            + (title.getLineCount() > 1 ? title.getLayout().getLineWidth(1) : -1)
                            + ", fade=" + fade, fade.isEmpty());
                } else {
                    assertFalse("Hidden text requires an end fade", fade.isEmpty());
                    assertEquals(title.getCompoundPaddingTop() + title.getLayout().getLineTop(1),
                            fade.top, 1f);
                    assertEquals(title.getCompoundPaddingTop() + title.getLayout().getLineBottom(1),
                            fade.bottom, 1f);
                    assertTrue(fade.left >= title.getCompoundPaddingLeft());
                    assertTrue(fade.right <= title.getWidth() - title.getCompoundPaddingRight());
                    assertTrue(direction == View.LAYOUT_DIRECTION_RTL
                            ? fade.centerX() < title.getWidth() / 2f
                            : fade.centerX() > title.getWidth() / 2f);
                }
            }
        }
        presenter.bindText(card, new Video());
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        android.graphics.RectF fade = org.robolectric.util.ReflectionHelpers.getField(title, "mFadeBounds");
        assertTrue("Rebinding must clear the old fade", fade.isEmpty());
    }

    @Test
    public void constrainedSelectedCardKeepsSideDetailsAndFullWidthTitleInsideRtlColumn() {
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        ComplexImageCardView card = (ComplexImageCardView) presenter
                .onCreateViewHolder(new FrameLayout(activity)).view;
        presenter.bindText(card, productionVideo());
        card.setMainImageDimensions(240, 135);
        card.setSelected(true);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.measure(View.MeasureSpec.makeMeasureSpec(240, View.MeasureSpec.AT_MOST), 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        assertEquals(240, card.getWidth());
        View image = card.findViewById(R.id.main_image_wrapper);
        View details = card.findViewById(R.id.browse_card_details);
        assertTrue(details.getRight() <= image.getLeft());
        assertTrue(image.getRight() <= card.getWidth() - card.getPaddingRight());
        assertTrue(details.getLeft() >= card.getPaddingLeft());
        TextView title = card.findViewById(R.id.title_text);
        assertTrue(title.getWidth() > image.getWidth());
        assertTrue(card.findViewById(R.id.info_field).getTop() >= details.getBottom());
        Video missing = new Video();
        missing.title = "No channel details";
        presenter.bindText(card, missing);
        card.measure(0, 0);
        assertEquals(240, card.getMeasuredWidth());
        assertEquals(View.GONE, details.getVisibility());
        assertNull(card.findViewById(R.id.browse_card_avatar).getTag(R.id.browse_author_binding));
    }

    private ItemWrapper deserializeHomeItem(String json) {
        try {
            // Gson is the provider's runtime implementation dependency, not an exported app API.
            Class<?> gsonClass = Class.forName("com.google.gson.Gson");
            Object gson = gsonClass.getConstructor().newInstance();
            return (ItemWrapper) gsonClass.getMethod("fromJson", String.class, Class.class)
                    .invoke(gson, json, ItemWrapper.class);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot deserialize actual Home provider model", e);
        }
    }
    private Video productionVideo() {
        String json = "{\"gridVideoRenderer\":{\"videoId\":\"production-home\","
                + "\"title\":{\"simpleText\":\"Real Home title\"},"
                + "\"shortBylineText\":{\"runs\":[{\"text\":\"Uploader • literal bullet\","
                + "\"navigationEndpoint\":{\"browseEndpoint\":{\"browseId\":\"UCchannel\"}}}]},"
                + "\"shortViewCountText\":{\"simpleText\":\"12K views\"},"
                + "\"publishedTimeText\":{\"simpleText\":\"3 days ago\"}}}";
        Video video = Video.from(new WrapperMediaItem(deserializeHomeItem(json)));
        video.authorImageUrl = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=";
        return video;
    }

    @Test
    public void committedTvHomeFixtureExposesDedicatedUploaderRowAndUnmodifiedStats() throws Exception {
        // Metadata excerpt from youtubeapi/src/test/resources/browse/tv/2025.07.30_home.json.
        java.io.InputStream stream = getClass().getResourceAsStream("/browse/home-tv-tile.json");
        assertNotNull(stream);
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        try {
            byte[] bytes = new byte[4096];
            int count;
            while ((count = stream.read(bytes)) != -1) {
                output.write(bytes, 0, count);
            }
        } finally {
            stream.close();
        }
        Video video = Video.from(new WrapperMediaItem(deserializeHomeItem(output.toString("UTF-8"))));
        assertEquals("\u041c\u043e\u0439 \u041a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440", video.author);
        assertEquals("358K views \u2022 3 months ago", video.browseMetadata.toString());
        assertEquals("358K views", video.browseViewCount.toString());
        assertEquals("3 months ago", video.browseUploadDate);
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(activity));
        presenter.onBindViewHolder(holder, Video.fromString(Video.from(video).toString()));
        assertEquals(View.GONE, holder.view.findViewById(R.id.content_text).getVisibility());
        holder.view.setSelected(true);
        assertEquals(View.VISIBLE, holder.view.findViewById(R.id.browse_card_stats).getVisibility());
        assertEquals("358 K views",
                ((TextView) holder.view.findViewById(R.id.browse_card_stats)).getText().toString());
        assertEquals("3 months ago",
                ((TextView) holder.view.findViewById(R.id.browse_card_upload_date)).getText().toString());
        String combined = "{\"tileRenderer\":{\"style\":\"TILE_STYLE_YTLR_DEFAULT\","
                + "\"contentType\":\"TILE_CONTENT_TYPE_VIDEO\",\"metadata\":{\"tileMetadataRenderer\":"
                + "{\"lines\":[{\"lineRenderer\":{\"items\":[{\"lineItemRenderer\":{\"text\":"
                + "{\"runs\":[{\"text\":\"Ambiguous uploader \u2022 views \u2022 date\"}]}}}]}}]}}}}";
        Video unknown = Video.from(new WrapperMediaItem(deserializeHomeItem(combined)));
        assertNull("A single combined subtitle is not a creator row", unknown.author);
        assertEquals("Ambiguous uploader \u2022 views \u2022 date", unknown.browseMetadata.toString());
    }

    @Test
    public void actualKotlinHomeProviderCopyAndSerializationKeepStructuredMetadata() {
        Video original = productionVideo();
        assertEquals("Uploader • literal bullet", original.author);
        assertTrue(original.browseMetadata.toString().contains("12K views"));
        assertTrue(original.browseMetadata.toString().contains("3 days ago"));
        Video restored = Video.fromString(Video.from(original).toString());
        assertNotNull(restored);
        assertEquals("12K views", restored.browseViewCount.toString());
        assertEquals("3 days ago", restored.browseUploadDate);
        assertEquals(original.author, restored.author);
        assertEquals(original.browseMetadata.toString(), restored.browseMetadata.toString());
        Video converted = Video.from(com.liskovsoft.smartyoutubetv2.common.app.models.data.SimpleMediaItem.from(restored));
        assertEquals(original.author, converted.author);
        assertEquals(original.browseMetadata.toString(), converted.browseMetadata.toString());
        assertEquals(original.browseViewCount.toString(), converted.browseViewCount.toString());
        assertEquals(original.browseUploadDate, converted.browseUploadDate);
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(activity));
        presenter.onBindViewHolder(holder, restored);
        assertEquals(original.author, ((TextView) holder.view.findViewById(R.id.content_text)).getText().toString());
        holder.view.setSelected(true);
        assertEquals(View.VISIBLE, holder.view.findViewById(R.id.browse_card_stats).getVisibility());
        assertTrue(((TextView) holder.view.findViewById(R.id.browse_card_upload_date))
                .getText().toString().contains("3 days ago"));
    }

    @Test
    public void actualTileModelIdentifiesChannelLinkWithoutSplittingLocalizedLines() {
        String json = "{\"tileRenderer\":{\"contentType\":\"TILE_CONTENT_TYPE_VIDEO\","
                + "\"onSelectCommand\":{\"watchEndpoint\":{\"videoId\":\"tile-home\"}},"
                + "\"metadata\":{\"tileMetadataRenderer\":{\"title\":{\"simpleText\":\"Tile\"},"
                + "\"lines\":[{\"lineRenderer\":{\"items\":[{\"lineItemRenderer\":{\"text\":"
                + "{\"runs\":[{\"text\":\"Uploader • not a separator\","
                + "\"navigationEndpoint\":{\"browseEndpoint\":{\"browseId\":\"UCtile\"}}}]}}}]}},"
                + "{\"lineRenderer\":{\"items\":[{\"lineItemRenderer\":{\"text\":{\"simpleText\":"
                + "\"1M vues • il y a 2 jours\"}}}]}}]}}}}";
        Video video = Video.from(new WrapperMediaItem(deserializeHomeItem(json)));
        assertEquals("Uploader • not a separator", video.author);
        assertEquals("UCtile", video.channelId);
        assertEquals("1M vues • il y a 2 jours", video.browseMetadata.toString());
    }

    @Test
    public void actualLockupModelUsesAttributedChannelLinkAndKeepsOtherMetadataParts() {
        String json = "{\"lockupViewModel\":{\"metadata\":{\"lockupMetadataViewModel\":"
                + "{\"title\":{\"content\":\"Modern Home\"},\"metadata\":{\"contentMetadataViewModel\":"
                + "{\"metadataRows\":[{\"metadataParts\":[{\"text\":{\"content\":\"Channel • name\","
                + "\"commandRuns\":[{\"startIndex\":0,\"length\":14,\"onTap\":{\"innertubeCommand\":"
                + "{\"browseEndpoint\":{\"browseId\":\"UCmodern\"}}}}]}}]},"
                + "{\"metadataParts\":[{\"text\":{\"content\":\"42K views\"}},"
                + "{\"text\":{\"content\":\"yesterday\"}}]}]}}}}}}";
        Video video = Video.from(new WrapperMediaItem(deserializeHomeItem(json)));
        assertEquals("Channel • name", video.author);
        assertTrue(video.browseMetadata.toString().contains("42K views"));
        assertTrue(video.browseMetadata.toString().contains("yesterday"));
        assertFalse(video.browseMetadata.toString().contains("Channel"));
        assertEquals("UCmodern", video.channelId);
    }

    @Test
    public void productionEmbeddedChannelAvatarSurvivesAllCopiesAndOldFormatsRemainReadable() throws Exception {
        String json = "{\"gridVideoRenderer\":{\"videoId\":\"image-fixture\","
                + "\"channelThumbnailSupportedRenderers\":{\"channelThumbnailWithLinkRenderer\":"
                + "{\"thumbnail\":{\"thumbnails\":[{\"url\":\"https://example.invalid/channel.png\"}]}}}}}";
        WrapperMediaItem item = new WrapperMediaItem(deserializeHomeItem(json));
        assertEquals("https://example.invalid/channel.png", item.getAuthorImageUrl());
        Class<?> base = com.liskovsoft.youtubeapi.common.models.impl.mediaitem.BaseMediaItem.class;
        java.lang.reflect.Field companion = base.getDeclaredField("Companion");
        companion.setAccessible(true);
        Object parser = companion.get(null);
        java.lang.reflect.Method fromString = parser.getClass().getDeclaredMethod("fromString", String.class);
        fromString.setAccessible(true);
        assertEquals(item.getAuthorImageUrl(),
                ((com.liskovsoft.mediaserviceinterfaces.data.MediaItem)
                        fromString.invoke(parser, item.toString())).getAuthorImageUrl());
        for (int length : new int[]{7, 9}) {
            String legacy = android.text.TextUtils.join("&mi;",
                    java.util.Arrays.copyOf(item.toString().split("&mi;"), length));
            com.liskovsoft.mediaserviceinterfaces.data.MediaItem oldItem =
                    (com.liskovsoft.mediaserviceinterfaces.data.MediaItem) fromString.invoke(parser, legacy);
            assertNotNull(oldItem);
            assertNull(oldItem.getAuthorImageUrl());
        }
        Video video = Video.from(item);
        Video restored = Video.fromString(Video.from(video).toString());
        assertEquals(video.authorImageUrl, restored.authorImageUrl);
        assertEquals(video.authorImageUrl, com.liskovsoft.smartyoutubetv2.common.app.models.data
                .SimpleMediaItem.from(restored).getAuthorImageUrl());
        String[] fields = com.liskovsoft.sharedutils.helpers.Helpers.splitObj(restored.toString());
        assertEquals(28, fields.length);
        String old = com.liskovsoft.sharedutils.helpers.Helpers.mergeObj(
                (Object[]) java.util.Arrays.copyOf(fields, 25));
        assertNotNull(Video.fromString(old));
        assertNull(Video.fromString(old).authorImageUrl);
        String modern = "{\"lockupViewModel\":{\"metadata\":{\"lockupMetadataViewModel\":{\"image\":"
                + "{\"decoratedAvatarViewModel\":{\"avatar\":{\"avatarViewModel\":{\"image\":{\"sources\":"
                + "[{\"url\":\"https://example.invalid/modern.png\"}]}}}}}}}}}";
        assertEquals("https://example.invalid/modern.png",
                Video.from(new WrapperMediaItem(deserializeHomeItem(modern))).authorImageUrl);
        assertNull(Video.from(new WrapperMediaItem(deserializeHomeItem("{\"gridVideoRenderer\":{}}"))).authorImageUrl);
    }

    @Test
    public void realCustomRowWrapperFocusShowsMetadataAndClearsActualInfoArea() {
        Activity activity = activity();
        CustomListRowPresenter rowPresenter = new CustomListRowPresenter(true);
        Presenter.ViewHolder row = rowPresenter.onCreateViewHolder(new FrameLayout(activity));
        ArrayObjectAdapter videos = new ArrayObjectAdapter(new BrowseVideoCardPresenter());
        videos.add(productionVideo());
        videos.add(productionVideo());
        rowPresenter.onBindViewHolder(row, new ListRow(new HeaderItem("Recommended"), videos));
        BrowseNavigationLayout root = new BrowseNavigationLayout(activity, row.view,
                new BrowseNavigationModel(), item -> {});
        activity.setContentView(root);
        root.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1000, 700);
        rowPresenter.setRowViewSelected(row, true);
        ComplexImageCardView card = findCard(row.view);
        assertNotNull(card);
        card.requestFocus();
        org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idle();
        assertTrue(card.hasFocus());
        assertTrue("Native row selection must reach card", card.isSelected());
        assertEquals(View.VISIBLE, card.findViewById(R.id.browse_card_stats).getVisibility());
        assertEquals("Selection must not add an upper title strip", 2, root.getChildCount());
        assertTrue(((TextView) card.findViewById(R.id.browse_card_upload_date))
                .getText().toString().contains("3 days ago"));
        assertEquals(BrowseFonts.medium(activity),
                ((TextView) card.findViewById(R.id.title_text)).getTypeface());
        assertEquals(BrowseFonts.regular(activity),
                ((TextView) card.findViewById(R.id.content_text)).getTypeface());
        assertTrue(card.getBackground() instanceof com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseBackdrop.Frost);
        assertEquals(android.graphics.Color.TRANSPARENT,
                ((android.graphics.drawable.ColorDrawable) card.getInfoAreaBackground()).getColor());
        assertNotSame("Real presenter uses a wrapper", row.view, card.getParent());
        assertFalse(rowPresenter.getSelectEffectEnabled());
        assertFalse(rowPresenter.getShadowEnabled());
        assertFalse(rowPresenter.areChildRoundedCornersEnabled());
        for (View ancestor = (View) card.getParent(); ancestor != root;
                ancestor = (View) ancestor.getParent()) {
            assertFalse("No competing shadow/dimmer wrapper may cover frosting",
                    ancestor instanceof androidx.leanback.widget.ShadowOverlayContainer);
            if (ancestor.getBackground() instanceof android.graphics.drawable.ColorDrawable) {
                assertEquals(0, android.graphics.Color.alpha(
                        ((android.graphics.drawable.ColorDrawable) ancestor.getBackground()).getColor()));
            }
        }
        android.graphics.Bitmap composite = android.graphics.Bitmap.createBitmap(1000, 700,
                android.graphics.Bitmap.Config.ARGB_8888);
        root.draw(new android.graphics.Canvas(composite));
        card.setSelected(false);
        root.draw(new android.graphics.Canvas(composite));
        assertNull(card.getForeground());
        card.setSelected(true);
        root.draw(new android.graphics.Canvas(composite));
        assertTrue(card.getPaddingLeft() > 0);
        card.measure(0, 0);
        assertTrue(card.getMeasuredWidth()
                > new VideoCardPresenter().getCardDimensPx(activity).first);
        assertNull(card.getForeground());
        // Robolectric 4.6 does not rasterize BitmapShader; TV visual inspection belongs to the user.
    }
    @org.robolectric.annotation.Implements(ViewGroup.class)
    public static class DrawingViewGroupShadow extends org.robolectric.shadows.ShadowViewGroup {
        @org.robolectric.annotation.RealObject private ViewGroup view;

        @org.robolectric.annotation.Implementation
        protected void draw(android.graphics.Canvas canvas) {
            // Robolectric's legacy View.draw skips child dispatch; exercise Android's implementation.
            org.robolectric.shadow.api.Shadow.directlyOn(view, View.class, "draw",
                    org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.Canvas.class, canvas));
        }
    }

    private android.graphics.RectF drawingBoundsInParent(View view) {
        android.graphics.RectF bounds = new android.graphics.RectF(0, 0, view.getWidth(), view.getHeight());
        view.getMatrix().mapRect(bounds);
        bounds.offset(view.getLeft(), view.getTop());
        return bounds;
    }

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
    public void movingRightKeepsSelectionFirstAndTwoUpcomingTilesVisible() {
        Activity activity = activity();
        FrameLayout content = new FrameLayout(activity);
        content.setId(R.id.scale_frame);
        BrowseNavigationModel navigation = new BrowseNavigationModel();
        BrowseNavigationLayout root = new BrowseNavigationLayout(
                activity, content, navigation, item -> {});
        activity.setContentView(root);
        CustomListRowPresenter presenter = new CustomListRowPresenter(true);
        Presenter.ViewHolder row = presenter.onCreateViewHolder(content);
        content.addView(row.view);
        ArrayObjectAdapter videos = new ArrayObjectAdapter(new BrowseVideoCardPresenter());
        for (int i = 0; i < 5; i++) {
            Video video = productionVideo();
            video.videoId = "leading-" + i;
            videos.add(video);
        }
        presenter.onBindViewHolder(row, new ListRow(new HeaderItem("Recommended"), videos));
        layoutWide(root);
        presenter.setRowViewSelected(row, true);
        androidx.leanback.widget.ListRowPresenter.ViewHolder actual =
                (androidx.leanback.widget.ListRowPresenter.ViewHolder) presenter.getRowViewHolder(row);
        actual.getGridView().setSelectedPosition(1);
        for (int cycle = 0; cycle < 3; cycle++) {
            org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idle();
            layoutWide(root);
            actual.getItemViewHolder(1).view.requestFocus();
        }
        org.robolectric.Shadows.shadowOf(activity.getMainLooper())
                .idleFor(300, java.util.concurrent.TimeUnit.MILLISECONDS);
        layoutWide(root);
        View selected = actual.getItemViewHolder(1).view;
        assertTrue(selected.isSelected());
        assertTrue("Selected tile must remain at the leading edge",
                drawingBoundsInParent(selected).left >= -1
                        && drawingBoundsInParent(selected).left < selected.getWidth() / 4f);
        Presenter.ViewHolder previous = actual.getItemViewHolder(0);
        if (previous != null) {
            assertTrue("Previous tile should be outside the viewport",
                    drawingBoundsInParent(previous.view).right <= 1);
        }
        for (int next : new int[]{2, 3}) {
            Presenter.ViewHolder upcoming = actual.getItemViewHolder(next);
            assertNotNull("Two upcoming tiles must remain available", upcoming);
            assertTrue(drawingBoundsInParent(upcoming.view).left >= 0);
            assertTrue(drawingBoundsInParent(upcoming.view).right <= actual.getGridView().getWidth());
        }
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
        assertFalse("Off-screen previous videos must not be mistaken for the sidebar boundary",
                navigation.isRailFocused());
        org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idle();
        layoutWide(root);
        assertEquals("Left must still reach the previous adapter item", 0,
                actual.getGridView().getSelectedPosition());
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
        assertTrue("Left at the first video must still open the sidebar", navigation.isRailFocused());
        presenter.onUnbindViewHolder(row);
    }

    private void layoutWide(FrameLayout root) {
        root.measure(View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 2000, 700);
    }

    @Test
    public void finalSelectionAlignsInBothDirectionsAndRecycledShortsRowsKeepTheirOwnAlignment() {
        for (int direction : new int[]{View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL}) {
            Activity activity = activity();
            FrameLayout root = new FrameLayout(activity);
            activity.setContentView(root);
            CustomListRowPresenter presenter = new CustomListRowPresenter(true);
            Presenter.ViewHolder row = presenter.onCreateViewHolder(root);
            root.addView(row.view);
            androidx.leanback.widget.ListRowPresenter.ViewHolder actual =
                    (androidx.leanback.widget.ListRowPresenter.ViewHolder) presenter.getRowViewHolder(row);
            actual.getGridView().setLayoutDirection(direction);
            int originalAlignment = actual.getGridView().getWindowAlignment();
            float originalPercent = actual.getGridView().getWindowAlignmentOffsetPercent();
            ArrayObjectAdapter videos = new ArrayObjectAdapter(new BrowseVideoCardPresenter());
            for (int i = 0; i < 5; i++) videos.add(productionVideo());
            presenter.onBindViewHolder(row, new ListRow(new HeaderItem("Recommended"), videos));
            layoutWide(root);
            presenter.setRowViewSelected(row, true);
            actual.getGridView().setSelectedPosition(4);
            for (int cycle = 0; cycle < 3; cycle++) {
                org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idle();
                layoutWide(root);
                actual.getItemViewHolder(4).view.requestFocus();
            }
            org.robolectric.Shadows.shadowOf(activity.getMainLooper())
                    .idleFor(300, java.util.concurrent.TimeUnit.MILLISECONDS);
            layoutWide(root);
            View selected = actual.getItemViewHolder(4).view;
            android.graphics.RectF bounds = drawingBoundsInParent(selected);
            assertTrue(selected.isSelected());
            if (direction == View.LAYOUT_DIRECTION_LTR) {
                assertTrue(bounds.left >= -1 && bounds.left < selected.getWidth() / 4f);
            } else {
                assertTrue(bounds.right <= actual.getGridView().getWidth() + 1);
                assertTrue(bounds.right > actual.getGridView().getWidth() - selected.getWidth() / 4f);
            }
            Presenter.ViewHolder previous = actual.getItemViewHolder(3);
            if (previous != null) {
                android.graphics.RectF previousBounds = drawingBoundsInParent(previous.view);
                assertTrue(direction == View.LAYOUT_DIRECTION_LTR
                        ? previousBounds.right <= 1
                        : previousBounds.left >= actual.getGridView().getWidth() - 1);
            }
            assertEquals("End-of-row alignment must not fabricate tiles", 5, videos.size());
            ArrayObjectAdapter shorts = new ArrayObjectAdapter(new ShortsCardPresenter());
            shorts.add(new Video());
            presenter.onBindViewHolder(row, new ListRow(new HeaderItem("Shorts"), shorts));
            assertEquals(originalAlignment, actual.getGridView().getWindowAlignment());
            assertEquals(originalPercent, actual.getGridView().getWindowAlignmentOffsetPercent(), 0);
            presenter.onUnbindViewHolder(row);
        }
    }

    @Test
    public void realCustomRowsReserveAllMetadataWithoutShakingFollowingRowOnHorizontalFocus() {
        Activity activity = activity();
        LinearLayout stack = new LinearLayout(activity);
        stack.setOrientation(LinearLayout.VERTICAL);
        activity.setContentView(stack);
        CustomListRowPresenter presenter = new CustomListRowPresenter(true);
        Presenter.ViewHolder firstRow = presenter.onCreateViewHolder(stack);
        Presenter.ViewHolder followingRow = presenter.onCreateViewHolder(stack);
        stack.addView(firstRow.view);
        stack.addView(followingRow.view);
        ArrayObjectAdapter videos = new ArrayObjectAdapter(new BrowseVideoCardPresenter());
        for (int i : new int[]{1, 2, 5}) {
            Video video = new Video();
            video.title = repeatedText(i);
            video.author = repeatedText(i == 5 ? 3 : 1);
            video.browseMetadata = repeatedText(i == 5 ? 2 : 1);
            videos.add(video);
        }
        presenter.onBindViewHolder(firstRow, new ListRow(new HeaderItem("Recommended"), videos));
        ArrayObjectAdapter next = new ArrayObjectAdapter(new BrowseVideoCardPresenter());
        Video nextVideo = new Video();
        nextVideo.title = "Following row";
        next.add(nextVideo);
        presenter.onBindViewHolder(followingRow, new ListRow(new HeaderItem("Recently uploaded"), next));
        measureStack(stack);
        presenter.setRowViewSelected(firstRow, true);
        measureStack(stack);
        ComplexImageCardView card = findCard(firstRow.view);
        assertNotNull(card);
        card.requestFocus();
        org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idle();
        measureStack(stack);
        int rowTwoTop = followingRow.view.getTop();
        androidx.leanback.widget.ListRowPresenter.ViewHolder actual =
                (androidx.leanback.widget.ListRowPresenter.ViewHolder) presenter.getRowViewHolder(firstRow);
        for (int position : new int[]{1, 2, 1, 0, 2, 0, 1}) {
            actual.getGridView().setSelectedPosition(position);
            for (int cycle = 0; cycle < 3; cycle++) {
                org.robolectric.Shadows.shadowOf(activity.getMainLooper()).idle();
                measureStack(stack);
                Presenter.ViewHolder tile = actual.getItemViewHolder(position);
                assertNotNull(tile);
                tile.view.requestFocus();
                measureStack(stack);
                assertEquals("Horizontal focus must not reflow row two", rowTwoTop, followingRow.view.getTop());
            }
            ComplexImageCardView selected = (ComplexImageCardView) actual.getItemViewHolder(position).view;
            assertTrue(selected.isSelected());
            Presenter.ViewHolder nextHolder = actual.getItemViewHolder(position + 1);
            if (nextHolder != null) {
                assertTrue("Expanded selection must push its next thumbnail, not overlap it",
                        selected.getRight() <= nextHolder.view.getLeft());
                float zoom = selected.getResources().getFraction(R.fraction.lb_focus_zoom_factor_small, 1, 1);
                for (float scale : new float[]{1f, (1f + zoom) / 2f, zoom}) {
                    selected.setScaleX(scale);
                    nextHolder.view.setScaleX(zoom);
                    android.graphics.RectF selectedBounds = drawingBoundsInParent(selected);
                    android.graphics.RectF nextBounds = drawingBoundsInParent(nextHolder.view);
                    assertTrue("Focus transforms must not overlap the neighbouring tile",
                            selectedBounds.right <= nextBounds.left);
                }
                nextHolder.view.setScaleX(1f);
            }
            for (int id : new int[]{R.id.title_text}) {
                TextView label = selected.findViewById(id);
                assertEquals(2, label.getMaxLines());
                assertTrue(label.getHeight() >= 2 * label.getLineHeight());
            }

            android.graphics.Rect bounds = new android.graphics.Rect();
            selected.getDrawingRect(bounds);
            stack.offsetDescendantRectToMyCoords(selected, bounds);
            assertTrue("Zoomed metadata must clear row two",
                    bounds.bottom + Math.ceil(selected.getHeight() * .05) <= followingRow.view.getTop());
        }
        java.util.Map<?, ?> sizing = org.robolectric.util.ReflectionHelpers.getField(presenter, "mSizing");
        BrowseRowSizing measured = (BrowseRowSizing) sizing.get(presenter.getRowViewHolder(firstRow));
        assertEquals("Compact row height is measured once per image width", 1, measured.measurements);
        videos.add(Video.from((Video) videos.get(0)));
        assertEquals("Duplicate data does not change compact height", 1, measured.measurements);
        measureStack(stack);
        assertEquals("Appending shorter data must retain a largest last envelope",
                rowTwoTop, followingRow.view.getTop());
        Video updated = Video.from((Video) videos.get(0));
        updated.title = repeatedText(12);
        videos.replace(0, updated);
        assertEquals("Long titles do not require a different row envelope", 1, measured.measurements);
        measureStack(stack);
        assertEquals("Long titles must not consume thumbnail rows", rowTwoTop, followingRow.view.getTop());
        System.out.println("r5-row-envelope: stable row2 top=" + rowTwoTop
                + ", updated-data top=" + followingRow.view.getTop()
                + ", native focus cycles=21, measured envelopes=" + measured.measurements);
        presenter.onUnbindViewHolder(firstRow);
        presenter.onUnbindViewHolder(followingRow);
        assertTrue(sizing.isEmpty());
    }

    @Test
    public void longCompactTitleDoesNotInterceptVerticalRowNavigation() {
        Activity activity = activity();
        VerticalGridView grid = new VerticalGridView(activity);
        grid.setColumnWidth(ViewGroup.LayoutParams.WRAP_CONTENT);
        ArrayObjectAdapter videos = new ArrayObjectAdapter(new BrowseVideoCardPresenter());
        Video video = new Video();
        video.title = repeatedText(24);
        video.author = repeatedText(4);
        videos.add(video);
        Video following = new Video();
        following.title = "Next video";
        videos.add(following);
        grid.setAdapter(new ItemBridgeAdapter(videos));
        activity.setContentView(grid);
        int width = View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY);
        grid.measure(width, height);
        grid.layout(0, 0, 1000, 400);
        ComplexImageCardView card = findCard(grid);
        assertNotNull(card);
        card.setSelected(true);
        grid.measure(width, height);
        grid.layout(0, 0, 1000, 400);
        assertTrue(card.getHeight() < grid.getHeight());
        assertFalse(new BrowseVideoCardPresenter().onCardKeyEvent(card,
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)));
        assertEquals(2, ((TextView) card.findViewById(R.id.title_text)).getMaxLines());
    }

    private String repeatedText(int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            // Legacy Robolectric's native line-break stub does not break at spaces.
            // Paragraphs exercise real TextView/RelativeLayout/Leanback height measurement.
            text.append("Full wrapping landscape title and uploader with several readable words.\n");
        }
        return text.toString();
    }

    private void measureStack(LinearLayout stack) {
        stack.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY), 0);
        stack.layout(0, 0, stack.getMeasuredWidth(), stack.getMeasuredHeight());
    }

    private ComplexImageCardView findCard(View view) {
        if (view instanceof ComplexImageCardView) {
            return (ComplexImageCardView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ComplexImageCardView card = findCard(group.getChildAt(i));
                if (card != null) {
                    return card;
                }
            }
        }
        return null;
    }

    @Test
    public void selectedMetadataStaysSeparateAndRecyclingClearsIt() throws Exception {
        Activity activity = activity();
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(activity));
        VideoItem provider = new VideoItem() {
            @Override public CharSequence getUserName() { return "Uploader • literal bullet"; }
            @Override public String getPublishedDate() { return "3 days ago"; }
            @Override public CharSequence getViewCountText() { return "12,345 views"; }
        };
        Video video = Video.from(YouTubeMediaItem.from(provider));
        video.title = "Feed title";
        java.lang.reflect.Field fullTitle = Video.class.getDeclaredField("metadataTitle");
        fullTitle.setAccessible(true);
        fullTitle.set(video, "Full metadata title");
        presenter.onBindViewHolder(holder, video);
        TextView stats = holder.view.findViewById(R.id.browse_card_stats);
        TextView age = holder.view.findViewById(R.id.browse_card_upload_date);
        TextView author = holder.view.findViewById(R.id.content_text);
        TextView title = holder.view.findViewById(R.id.title_text);
        assertEquals("Full metadata title", title.getText().toString());
        assertEquals("Uploader • literal bullet", author.getText().toString());
        assertTrue(stats.getText().toString().contains("12,345 views"));
        assertEquals("3 days ago", age.getText().toString());
        assertFalse(stats.getText().toString().contains("Uploader"));
        assertEquals(View.GONE, stats.getVisibility());
        holder.view.setSelected(true);
        assertEquals(View.VISIBLE, stats.getVisibility());
        holder.view.setSelected(false);
        assertEquals(View.GONE, stats.getVisibility());
        holder.view.setSelected(true);
        Video missing = new Video();
        missing.title = "Next video";
        missing.secondTitle = "Ambiguous localized combined info • not safely splittable";
        presenter.onBindViewHolder(holder, missing);
        assertEquals("", stats.getText().toString());
        assertEquals(View.GONE, stats.getVisibility());
        assertEquals("", author.getText().toString());
        assertEquals(View.GONE, author.getVisibility());
        presenter.onBindViewHolder(holder, video);
        presenter.onUnbindViewHolder(holder);
        assertEquals("", stats.getText().toString());
        assertEquals(View.GONE, stats.getVisibility());
    }

    @Test
    public void tileProviderRetainsRealTextWithoutGuessingDates() {
        TileItem provider = new TileItem() {
            @Override public String getPublishedTime() { return "24 October 2026"; }
            @Override public String getViewCountText() { return "1.2M views"; }
        };
        YouTubeMediaItem item = YouTubeMediaItem.from(provider);
        assertTrue(item.getBrowseMetadata().toString().contains("24 October 2026"));
        assertTrue(item.getBrowseMetadata().toString().contains("1.2M views"));
        assertNull(new YouTubeMediaItem().getBrowseMetadata());
    }

    @Test
    public void outerClipUsesActualCardBoundsAfterNativeLayoutAndSyntheticSizeCallback() throws Exception {
        Activity activity = activity();
        ComplexImageCardView card = (ComplexImageCardView) new BrowseVideoCardPresenter()
                .onCreateViewHolder(new FrameLayout(activity)).view;
        card.setTitleText("A wrapping Browse title with enough words for selection");
        card.setContentText("Uploader");
        java.lang.reflect.Method sizeChanged = View.class.getDeclaredMethod(
                "onSizeChanged", int.class, int.class, int.class, int.class);
        sizeChanged.setAccessible(true);
        for (int state = 0; state < 3; state++) {
            card.setSelected(state != 0);
            card.setMainImageDimensions(state == 2 ? 320 : 240, 135);
            card.measure(0, 0);
            card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
            assertTrue(card.getWidth() > 0);
            assertTrue(card.getHeight() > 0);
            // BaseCardView also sends this synthetic callback after every native layout.
            sizeChanged.invoke(card, 0, 0, card.getWidth(), card.getHeight());
            assertOuterClipMatchesCardAtDispatch(card);
            assertOuterClipMatchesCardAtDispatch(card);
        }
    }

    private void assertOuterClipMatchesCardAtDispatch(View card) throws Exception {
        java.lang.reflect.Method dispatch = com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseImageCardView.class.getDeclaredMethod(
                "dispatchDraw", android.graphics.Canvas.class);
        dispatch.setAccessible(true);
        RuntimeException clipObserved = new RuntimeException("Outer clip observed");
        android.graphics.Canvas canvas = new android.graphics.Canvas() {
            @Override
            public boolean clipPath(android.graphics.Path path) {
                android.graphics.RectF bounds = new android.graphics.RectF();
                path.computeBounds(bounds, true);
                assertFalse("Outer clip must not be empty after native layout", bounds.isEmpty());
                assertEquals(0, bounds.left, 0);
                assertEquals(0, bounds.top, 0);
                assertEquals(card.getWidth(), bounds.right, 0);
                assertEquals(card.getHeight(), bounds.bottom, 0);
                // Stop before child rasterization: only the actual outer clip is under test.
                throw clipObserved;
            }
        };
        try {
            dispatch.invoke(card, canvas);
            fail("dispatchDraw must apply the outer clip");
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() != clipObserved) {
                throw new AssertionError("Invalid outer clip at dispatchDraw", e.getCause());
            }
        }
    }

    @Test
    public void selectedCardKeepsTwoTitleLinesAndCollapsesAbsentMetadata() {
        Activity activity = activity();
        ComplexImageCardView card = (ComplexImageCardView) new BrowseVideoCardPresenter()
                .onCreateViewHolder(new FrameLayout(activity)).view;
        card.setMainImageDimensions(240, 135);
        TextView title = card.findViewById(R.id.title_text);
        TextView uploader = card.findViewById(R.id.content_text);
        String longText = "Full wrapping text without truncation and with plenty of words "
                + "to require several lines in a landscape card.\n";
        title.setText(longText + longText + longText);
        uploader.setText(longText + longText);
        card.setSelected(false);
        card.measure(0, 0);
        int collapsed = card.getMeasuredHeight();
        card.setSelected(true);
        card.measure(0, 0);
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        assertEquals(collapsed, card.getMeasuredHeight());
        assertEquals(2, title.getMaxLines());
        assertTrue(title.getLineCount() >= 2);
        assertEquals(View.VISIBLE, card.findViewById(R.id.browse_card_uploader).getVisibility());
        assertTrue("Long titles must be capped at two visible lines",
                title.getHeight() < title.getLineHeight() * 3);
        assertNull(title.getEllipsize());
        assertNull(uploader.getEllipsize());
        card.setSelected(false);
        card.measure(0, 0);
        assertEquals(collapsed, card.getMeasuredHeight());
    }

    @Test
    public void browseCardUsesOneNormalWidthFadingTitleLine() {
        Activity activity = activity();
        View card = new BrowseVideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        TextView title = card.findViewById(R.id.title_text);
        TextView subtitle = card.findViewById(R.id.content_text);
        assertEquals(1, title.getMaxLines());
        assertEquals(BrowseFonts.medium(activity), title.getTypeface());
        assertEquals(com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFadingTitleView.class, title.getClass());
        assertEquals(BrowseFonts.regular(activity), subtitle.getTypeface());
        assertNotEquals(title.getCurrentTextColor(), subtitle.getCurrentTextColor());
        card.setSelected(true);
        assertNotEquals(title.getCurrentTextColor(), subtitle.getCurrentTextColor());
    }

    @Test
    public void defaultPresenterKeepsItsOwnAppearance() {
        Activity activity = activity();
        VideoCardPresenter presenter = new VideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(new FrameLayout(activity));
        View defaultCard = holder.view;
        View browseCard = new BrowseVideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        TextView defaultTitle = defaultCard.findViewById(R.id.title_text);
        TextView browseTitle = browseCard.findViewById(R.id.title_text);
        assertNotEquals(defaultTitle.getTypeface(), browseTitle.getTypeface());
        assertNotEquals(TextView.class, defaultTitle.getClass());
        Video video = new Video();
        video.title = "Unchanged generic title";
        video.secondTitle = "Uploader • 1M views • 2 days ago";
        video.author = "Uploader";
        presenter.onBindViewHolder(holder, video);
        assertEquals(video.secondTitle,
                ((TextView) defaultCard.findViewById(R.id.content_text)).getText().toString());
        assertNull(defaultCard.findViewById(R.id.browse_card_stats));
    }

    @Test
    public void genericRowsKeepNativeDecorationAndSupportSearchSelectorsWithoutPresenterEnumeration() {
        Activity activity = activity();
        CustomListRowPresenter presenter = new CustomListRowPresenter();
        assertTrue(presenter.getShadowEnabled());
        assertTrue(presenter.areChildRoundedCornersEnabled());
        ArrayObjectAdapter items = new ArrayObjectAdapter(new androidx.leanback.widget.PresenterSelector() {
            @Override public Presenter getPresenter(Object item) {
                return new VideoCardPresenter();
            }
        });
        Presenter.ViewHolder row = presenter.onCreateViewHolder(new FrameLayout(activity));
        presenter.onBindViewHolder(row, new ListRow(new HeaderItem("Search"), items));
        java.util.Map<?, ?> sizing = org.robolectric.util.ReflectionHelpers.getField(presenter, "mSizing");
        assertTrue(sizing.isEmpty());
        presenter.onUnbindViewHolder(row);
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
    public void focusUsesGlassWithoutForegroundOutline() {
        Activity activity = activity();
        ComplexImageCardView card = (ComplexImageCardView) new BrowseVideoCardPresenter()
                .onCreateViewHolder(new FrameLayout(activity)).view;
        Drawable unfocused = card.getForeground();
        card.setSelected(true);
        assertNull(unfocused);
        assertNull(card.getForeground());
    }

    @Test
    public void actualDurationBadgeUsesBrowseRobotoOnly() {
        Activity activity = activity();
        View browse = new BrowseVideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        View generic = new VideoCardPresenter().onCreateViewHolder(new FrameLayout(activity)).view;
        assertEquals(BrowseFonts.regular(activity),
                ((TextView) browse.findViewById(R.id.extra_text_badge)).getTypeface());
        assertNotEquals(BrowseFonts.regular(activity),
                ((TextView) generic.findViewById(R.id.extra_text_badge)).getTypeface());
    }

    @Test
    public void selectedSideDetailsBindChannelAvatarAndClearItOnRebind() {
        Activity activity = activity();
        FrameLayout content = new FrameLayout(activity);
        BrowseNavigationLayout root = new BrowseNavigationLayout(activity, content,
                new BrowseNavigationModel(), item -> {});
        activity.setContentView(root);
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder holder = presenter.onCreateViewHolder(content);
        content.addView(holder.view);
        Video video = productionVideo();
        video.channelId = null;
        presenter.onBindViewHolder(holder, video);
        holder.view.setSelected(true);
        root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 960, 540);
        android.widget.ImageView avatar = holder.view.findViewById(R.id.browse_card_avatar);
        TextView uploader = holder.view.findViewById(R.id.content_text);
        assertEquals(View.VISIBLE, avatar.getVisibility());
        assertEquals(avatar.getWidth(), avatar.getHeight());
        assertTrue(avatar.getWidth() > 0);
        assertTrue("Details must sit beside this card's thumbnail",
                holder.view.findViewById(R.id.browse_card_details).getLeft()
                        >= holder.view.findViewById(R.id.main_image_wrapper).getRight());
        assertEquals(View.VISIBLE, holder.view.findViewById(R.id.browse_card_uploader).getVisibility());
        com.bumptech.glide.request.Request old =
                new com.bumptech.glide.request.target.DrawableImageViewTarget(avatar).getRequest();
        assertNotNull(old);
        Video rebound = new Video();
        rebound.title = "Different video";
        rebound.author = "Different channel";
        presenter.onBindViewHolder(holder, rebound);
        assertTrue(old.isCleared());
        assertNull(new com.bumptech.glide.request.target.DrawableImageViewTarget(avatar).getRequest());
        assertEquals("Different channel", uploader.getText().toString());
        assertNotNull(avatar.getDrawable());
        presenter.onUnbindViewHolder(holder);
        assertNull(avatar.getTag(R.id.browse_author_binding));
        assertEquals(View.GONE, holder.view.findViewById(R.id.browse_card_details).getVisibility());
        assertEquals("", uploader.getText().toString());
    }

    @Test
    public void focusKeepsTitlesInCardsAndSideMetadataDoesNotIncreaseCardHeight() {
        Activity activity = activity();
        LinearLayout content = new LinearLayout(activity);
        BrowseNavigationLayout root = new BrowseNavigationLayout(activity, content,
                new BrowseNavigationModel(), item -> {});
        activity.setContentView(root);
        BrowseVideoCardPresenter presenter = new BrowseVideoCardPresenter();
        Presenter.ViewHolder first = presenter.onCreateViewHolder(content);
        Presenter.ViewHolder second = presenter.onCreateViewHolder(content);
        content.addView(first.view);
        content.addView(second.view);
        Video shortVideo = new Video();
        shortVideo.title = "Same title";
        shortVideo.author = "First channel";
        shortVideo.browseMetadata = "12K views - yesterday";
        shortVideo.browseViewCount = "12K views";
        shortVideo.browseUploadDate = "yesterday";
        presenter.onBindViewHolder(first, shortVideo);
        Video longVideo = Video.from(shortVideo);
        longVideo.author = repeatedText(20);
        longVideo.browseMetadata = repeatedText(20);
        longVideo.browseViewCount = repeatedText(20);
        presenter.onBindViewHolder(second, longVideo);
        first.view.setSelected(true);
        second.view.setSelected(true);
        first.view.measure(0, 0);
        second.view.measure(0, 0);
        assertEquals(first.view.getMeasuredHeight(), second.view.getMeasuredHeight());
        root.measure(View.MeasureSpec.makeMeasureSpec(1400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1400, 800);
        first.view.requestFocus();
        assertEquals(shortVideo.author, ((TextView) first.view.findViewById(R.id.content_text))
                .getText().toString());
        second.view.requestFocus();
        assertEquals(longVideo.author, ((TextView) second.view.findViewById(R.id.content_text))
                .getText().toString());
        assertEquals(longVideo.browseViewCount.toString(),
                ((TextView) second.view.findViewById(R.id.browse_card_stats)).getText().toString());
        presenter.onUnbindViewHolder(first);
        assertEquals(2, root.getChildCount());
        presenter.onBindViewHolder(second, new Video());
        assertEquals(2, root.getChildCount());
        assertEquals("", ((TextView) second.view.findViewById(R.id.browse_card_stats)).getText().toString());
        root.setNavigationAvailable(false);
        assertEquals(0, ((FrameLayout.LayoutParams) content.getLayoutParams()).getMarginEnd());
    }
}
