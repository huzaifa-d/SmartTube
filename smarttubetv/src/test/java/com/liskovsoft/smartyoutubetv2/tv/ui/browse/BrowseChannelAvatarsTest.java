package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.bumptech.glide.request.Request;
import com.bumptech.glide.request.target.DrawableImageViewTarget;
import com.liskovsoft.googleapi.youtubedata3.impl.ItemMetadata;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.reactivex.subjects.PublishSubject;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class BrowseChannelAvatarsTest {
    private static final String PNG = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=";

    private ItemMetadata metadata(String channel, String url) {
        return (ItemMetadata) Proxy.newProxyInstance(ItemMetadata.class.getClassLoader(),
                new Class<?>[]{ItemMetadata.class}, (proxy, method, args) -> {
                    if ("getChannelId".equals(method.getName())) return channel;
                    if ("getCardImageUrl".equals(method.getName())) return url;
                    return null;
                });
    }

    @Test
    public void onlyAttachedUniqueChannelsAreBatchedAndAllSubscribersMustDetachToCancel() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        List<String[]> calls = new ArrayList<>();
        PublishSubject<List<ItemMetadata>> result = PublishSubject.create();
        BrowseChannelAvatars avatars = new BrowseChannelAvatars(channels -> {
            calls.add(channels);
            return result;
        });
        ImageView first = new ImageView(activity);
        ImageView second = new ImageView(activity);
        ImageView third = new ImageView(activity);
        avatars.bind(first, "UCone", null);
        avatars.bind(second, "UCone", null);
        avatars.bind(third, "UCtwo", null);
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertTrue("Unattached/recycled holders must not fetch channel details", calls.isEmpty());
        root.addView(first);
        root.addView(second);
        root.addView(third);
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertEquals(1, calls.size());
        assertEquals(Arrays.asList("UCone", "UCtwo"), Arrays.asList(calls.get(0)));
        assertTrue(result.hasObservers());
        root.removeView(first);
        assertTrue(result.hasObservers());
        root.removeView(second);
        assertTrue(result.hasObservers());
        root.removeView(third);
        assertFalse("No invisible channel lookup may continue", result.hasObservers());
    }

    @Test
    public void cachedProviderImageMakesRealCircularGlideRequestAndRebindingClearsOldRequest() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        List<String[]> calls = new ArrayList<>();
        PublishSubject<List<ItemMetadata>> result = PublishSubject.create();
        BrowseChannelAvatars avatars = new BrowseChannelAvatars(channels -> {
            calls.add(channels);
            return result;
        });
        ImageView avatar = new ImageView(activity);
        root.addView(avatar, new FrameLayout.LayoutParams(24, 24));
        avatars.bind(avatar, "UCone", null);
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        result.onNext(Arrays.asList(metadata("UCone", PNG)));
        result.onComplete();
        shadowOf(activity.getMainLooper()).idle();
        assertEquals(1, calls.size());
        Request request = new DrawableImageViewTarget(avatar).getRequest();
        assertNotNull("A real Glide target must be bound", request);
        assertEquals(PNG, ReflectionHelpers.getField(request, "model"));
        com.bumptech.glide.request.BaseRequestOptions<?> options = ReflectionHelpers.getField(request, "requestOptions");
        assertTrue(options.getTransformations().get(android.graphics.Bitmap.class)
                instanceof com.bumptech.glide.load.resource.bitmap.CircleCrop);
        avatars.bind(avatar, "UCone", null);
        assertEquals("Channel URL cache avoids a second lookup", 1, calls.size());
        assertTrue(request.isCleared());
        Request cached = new DrawableImageViewTarget(avatar).getRequest();
        assertEquals(PNG, ReflectionHelpers.getField(cached, "model"));
        avatars.bind(avatar, null, null);
        assertTrue(cached.isCleared());
        assertNull(new DrawableImageViewTarget(avatar).getRequest());
        assertNotNull("Missing image uses standard account placeholder", avatar.getDrawable());
        avatars.clear(avatar);
    }

    @Test
    public void embeddedImageSkipsLookupAndTransportErrorsCanRetryOnRebind() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        int[] calls = {0};
        BrowseChannelAvatars avatars = new BrowseChannelAvatars(channels -> {
            calls[0]++;
            return calls[0] == 1 ? io.reactivex.Observable.empty()
                    : io.reactivex.Observable.error(new IllegalStateException("fixture-only"));
        });
        ImageView avatar = new ImageView(activity);
        root.addView(avatar, new FrameLayout.LayoutParams(24, 24));
        avatars.bind(avatar, "UCembedded", PNG);
        assertEquals(0, calls[0]);
        assertEquals(PNG, ReflectionHelpers.getField(new DrawableImageViewTarget(avatar).getRequest(), "model"));
        avatars.bind(avatar, "UCmissing", null);
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertEquals(1, calls[0]);
        assertNotNull(avatar.getDrawable());
        avatars.bind(avatar, "UCmissing", null);
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertEquals("Transport failure must not permanently hide a channel icon", 2, calls[0]);
        avatars.clear(avatar);
    }

    @Test
    public void videoWithoutChannelIdResolvesChannelBeforeLoadingItsIconAndCachesIt() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        List<String[]> videoCalls = new ArrayList<>();
        List<String[]> channelCalls = new ArrayList<>();
        PublishSubject<List<ItemMetadata>> videos = PublishSubject.create();
        PublishSubject<List<ItemMetadata>> channels = PublishSubject.create();
        BrowseChannelAvatars avatars = new BrowseChannelAvatars(ids -> {
            channelCalls.add(ids);
            return channels;
        }, ids -> {
            videoCalls.add(ids);
            return videos;
        });
        ImageView avatar = new ImageView(activity);
        root.addView(avatar, new FrameLayout.LayoutParams(24, 24));
        avatars.bind(avatar, null, null, "tv-home-fixture");
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertEquals(Arrays.asList("tv-home-fixture"), Arrays.asList(videoCalls.get(0)));
        assertTrue(channelCalls.isEmpty());
        ItemMetadata video = (ItemMetadata) Proxy.newProxyInstance(ItemMetadata.class.getClassLoader(),
                new Class<?>[]{ItemMetadata.class}, (proxy, method, args) -> {
                    if ("getVideoId".equals(method.getName())) return "tv-home-fixture";
                    if ("getChannelId".equals(method.getName())) return "UCresolved";
                    if ("getCardImageUrl".equals(method.getName())) return "video-thumbnail-not-an-avatar";
                    return null;
                });
        videos.onNext(Arrays.asList(video));
        videos.onComplete();
        shadowOf(activity.getMainLooper()).idle();
        assertEquals(Arrays.asList("UCresolved"), Arrays.asList(channelCalls.get(0)));
        channels.onNext(Arrays.asList(metadata("UCresolved", PNG)));
        channels.onComplete();
        shadowOf(activity.getMainLooper()).idle();
        Request request = new DrawableImageViewTarget(avatar).getRequest();
        assertNotNull(request);
        assertEquals(PNG, ReflectionHelpers.getField(request, "model"));
        avatars.bind(avatar, null, null, "tv-home-fixture");
        assertTrue(request.isCleared());
        assertEquals(PNG, ReflectionHelpers.getField(new DrawableImageViewTarget(avatar).getRequest(), "model"));
        avatars.bind(avatar, "UCresolved", null);
        assertEquals(1, videoCalls.size());
        assertEquals(1, channelCalls.size());
        avatars.clear(avatar);
    }

    @Test
    public void detachedMissingIdentityCancelsVideoResolutionAndNeverLoadsStaleIcon() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        PublishSubject<List<ItemMetadata>> videos = PublishSubject.create();
        int[] channelCalls = {0};
        BrowseChannelAvatars avatars = new BrowseChannelAvatars(ids -> {
            channelCalls[0]++;
            return io.reactivex.Observable.just(Arrays.asList(metadata("UCresolved", PNG)));
        }, ids -> videos);
        ImageView avatar = new ImageView(activity);
        root.addView(avatar);
        avatars.bind(avatar, null, null, "missing-id");
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertTrue(videos.hasObservers());
        root.removeView(avatar);
        assertFalse(videos.hasObservers());
        videos.onComplete();
        assertEquals(0, channelCalls[0]);
        assertNull(new DrawableImageViewTarget(avatar).getRequest());
        avatars.clear(avatar);
    }

    @Test
    public void fiftyChannelBatchLimitAndOneActiveLookupBoundLargeVisibleSets() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        List<String[]> calls = new ArrayList<>();
        List<PublishSubject<List<ItemMetadata>>> results = new ArrayList<>();
        BrowseChannelAvatars avatars = new BrowseChannelAvatars(channels -> {
            calls.add(channels);
            PublishSubject<List<ItemMetadata>> result = PublishSubject.create();
            results.add(result);
            return result;
        });
        for (int i = 0; i < 51; i++) {
            ImageView image = new ImageView(activity);
            root.addView(image);
            avatars.bind(image, "UCfixture" + i, null);
        }
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertEquals(1, calls.size());
        assertEquals(50, calls.get(0).length);
        results.get(0).onComplete();
        shadowOf(activity.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS);
        assertEquals(2, calls.size());
        assertEquals(1, calls.get(1).length);
        assertFalse(results.get(0).hasObservers());
        assertTrue(results.get(1).hasObservers());
        root.removeAllViews();
        assertFalse(results.get(1).hasObservers());
        android.util.LruCache<?, ?> cache = ReflectionHelpers.getField(avatars, "mCache");
        assertEquals(256, cache.maxSize());
    }
}
