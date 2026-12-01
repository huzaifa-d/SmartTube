package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import io.reactivex.Observable;
import io.reactivex.plugins.RxJavaPlugins;
import io.reactivex.schedulers.Schedulers;
import io.reactivex.subjects.PublishSubject;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class BrowseSelectedDetailsTest {
    @Before public void synchronousIo() {
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> Schedulers.trampoline());
    }

    @After public void resetIo() {
        RxJavaPlugins.reset();
    }

    @Test
    public void onlyAttachedSelectionLoadsAndAuthoritativeDetailsSurviveTheCache() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        View card = new View(activity);
        card.setSelected(true);
        Video video = video("first");
        card.setTag(R.id.browse_card_video, video);
        PublishSubject<MediaItemMetadata> response = PublishSubject.create();
        AtomicInteger calls = new AtomicInteger();
        AtomicInteger updates = new AtomicInteger();
        BrowseSelectedDetails details = new BrowseSelectedDetails(item -> {
            calls.incrementAndGet();
            return response;
        });
        details.bind(card, video, updates::incrementAndGet);
        assertEquals(0, calls.get());
        root.addView(card);
        assertEquals(1, calls.get());
        response.onNext(metadata("first"));
        shadowOf(activity.getMainLooper()).idle();
        assertEquals("Sachet Parampara", video.author);
        assertEquals("UCchannel", video.channelId);
        assertEquals("85M views", video.browseViewCount);
        assertEquals("1 year ago", video.browseUploadDate);
        assertEquals("https://example.invalid/avatar.png", video.authorImageUrl);
        assertEquals(1, updates.get());
        details.clear(card);
        Video cached = video("first");
        cached.author = "Existing channel name";
        card.setTag(R.id.browse_card_video, cached);
        details.bind(card, cached, updates::incrementAndGet);
        assertEquals(1, calls.get());
        assertEquals("Existing channel name", cached.author);
        assertEquals("85M views", cached.browseViewCount);
        assertEquals(2, updates.get());
        details.clear(card);
    }

    @Test
    public void detachingOrRebindingCancelsTheOldVideoAndFailureDoesNotPoisonTheCache() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout root = new FrameLayout(activity);
        activity.setContentView(root);
        View card = new View(activity);
        root.addView(card);
        card.setSelected(true);
        PublishSubject<MediaItemMetadata> first = PublishSubject.create();
        PublishSubject<MediaItemMetadata> second = PublishSubject.create();
        AtomicInteger calls = new AtomicInteger();
        BrowseSelectedDetails details = new BrowseSelectedDetails(item ->
                calls.incrementAndGet() == 1 ? first : second);
        Video old = video("first");
        card.setTag(R.id.browse_card_video, old);
        details.bind(card, old, () -> fail("An obsolete video must not update the card"));
        assertTrue(first.hasObservers());
        Video replacement = video("second");
        card.setTag(R.id.browse_card_video, replacement);
        details.bind(card, replacement, () -> {});
        assertFalse(first.hasObservers());
        first.onNext(metadata("first"));
        assertNull(old.author);
        root.removeView(card);
        assertFalse(second.hasObservers());
        root.addView(card);
        assertTrue(second.hasObservers());
        second.onError(new IllegalStateException("fixture transport failure"));
        shadowOf(activity.getMainLooper()).idle();
        details.clear(card);
        AtomicInteger retries = new AtomicInteger();
        BrowseSelectedDetails retrying = new BrowseSelectedDetails(item -> {
            if (retries.incrementAndGet() == 1) return Observable.error(new IllegalStateException("fixture"));
            return Observable.just(metadata("second"));
        });
        retrying.bind(card, replacement, () -> {});
        shadowOf(activity.getMainLooper()).idle();
        retrying.clear(card);
        retrying.bind(card, replacement, () -> {});
        shadowOf(activity.getMainLooper()).idle();
        assertEquals(2, retries.get());
        assertEquals("Sachet Parampara", replacement.author);
        retrying.clear(card);
    }

    private Video video(String id) {
        Video video = new Video();
        video.videoId = id;
        video.browseMetadata = "Ambiguous channel \u2022 views \u2022 age";
        return video;
    }

    private MediaItemMetadata metadata(String id) {
        return (MediaItemMetadata) Proxy.newProxyInstance(MediaItemMetadata.class.getClassLoader(),
                new Class<?>[]{MediaItemMetadata.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getVideoId": return id;
                        case "getAuthor": return "Sachet Parampara";
                        case "getChannelId": return "UCchannel";
                        case "getViewCount": return "85M views";
                        case "getPublishedDate": return "1 year ago";
                        case "getAuthorImageUrl": return "https://example.invalid/avatar.png";
                        default: return null;
                    }
                });
    }
}
