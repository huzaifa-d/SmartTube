package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.text.TextUtils;
import android.util.LruCache;
import android.view.View;

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.disposables.Disposables;
import io.reactivex.schedulers.Schedulers;

/** Resolve only the selected tile, without cancelling the player's metadata subscription. */
public final class BrowseSelectedDetails {
    interface Source {
        Observable<MediaItemMetadata> load(Video video);
    }

    private static final String TAG = "BrowseSelectedDetails";
    private static final BrowseSelectedDetails INSTANCE = new BrowseSelectedDetails(video ->
            video.mediaItem != null
                    ? YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(video.mediaItem)
                    : YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(
                            video.videoId, video.playlistId, video.playlistIndex, video.playlistParams));
    private final Source mSource;
    private final LruCache<String, Details> mCache = new LruCache<>(128);

    BrowseSelectedDetails(Source source) {
        mSource = source;
    }

    public static BrowseSelectedDetails instance() {
        return INSTANCE;
    }

    public void bind(View card, Video video, Runnable updated) {
        Binding previous = (Binding) card.getTag(R.id.browse_selected_details);
        if (previous != null && previous.video == video) {
            previous.start();
            return;
        }
        clear(card);
        if (TextUtils.isEmpty(video.videoId) || !missing(video)) {
            return;
        }
        Binding binding = new Binding(card, video, updated);
        card.setTag(R.id.browse_selected_details, binding);
        card.addOnAttachStateChangeListener(binding);
        binding.start();
    }

    public void clear(View card) {
        Binding binding = (Binding) card.getTag(R.id.browse_selected_details);
        if (binding != null) {
            binding.onViewDetachedFromWindow(card);
            card.removeOnAttachStateChangeListener(binding);
            card.setTag(R.id.browse_selected_details, null);
        }
    }

    private static boolean missing(Video video) {
        return TextUtils.isEmpty(video.author) || TextUtils.isEmpty(video.browseViewCount)
                || TextUtils.isEmpty(video.browseUploadDate);
    }

    private static final class Details {
        final String author;
        final String channel;
        final String image;
        final CharSequence views;
        final String age;

        Details(MediaItemMetadata metadata) {
            author = metadata.getAuthor();
            channel = metadata.getChannelId();
            image = metadata.getAuthorImageUrl();
            views = metadata.getViewCount();
            age = metadata.getPublishedDate();
        }

        void apply(Video video) {
            if (TextUtils.isEmpty(video.author)) video.author = author;
            if (TextUtils.isEmpty(video.channelId)) video.channelId = channel;
            if (TextUtils.isEmpty(video.authorImageUrl)) video.authorImageUrl = image;
            if (TextUtils.isEmpty(video.browseViewCount)) video.browseViewCount = views;
            if (TextUtils.isEmpty(video.browseUploadDate)) video.browseUploadDate = age;
        }
    }

    private final class Binding implements View.OnAttachStateChangeListener {
        final View card;
        final Video video;
        final Runnable updated;
        Disposable request;
        boolean attempted;

        Binding(View card, Video video, Runnable updated) {
            this.card = card;
            this.video = video;
            this.updated = updated;
        }

        boolean current() {
            return card.getWindowToken() != null && card.isSelected()
                    && card.getTag(R.id.browse_selected_details) == this
                    && card.getTag(R.id.browse_card_video) == video;
        }

        void start() {
            if (attempted || !current()) return;
            attempted = true;
            Details cached = mCache.get(video.videoId);
            if (cached != null) {
                cached.apply(video);
                updated.run();
                return;
            }
            request = Disposables.empty();
            Disposable loaded = Observable.defer(() -> mSource.load(video))
                    .subscribeOn(Schedulers.io())
                    .switchIfEmpty(Observable.error(
                            new IllegalStateException("Selected metadata service returned no response")))
                    .take(1)
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(metadata -> {
                        if (!current()) return;
                        if (metadata.getVideoId() != null && !video.videoId.equals(metadata.getVideoId())) {
                            Log.e(TAG, "Selected metadata response has a different video ID");
                            return;
                        }
                        Details details = new Details(metadata);
                        if (!TextUtils.isEmpty(details.author)) {
                            mCache.put(video.videoId, details);
                        } else {
                            Log.e(TAG, "Selected metadata response is missing the channel name");
                        }
                        details.apply(video);
                        updated.run();
                    }, error -> Log.e(TAG, "Selected metadata lookup failed (%s)",
                            error.getClass().getSimpleName()));
            if (request != null) {
                request = loaded;
            } else {
                loaded.dispose();
            }
        }

        @Override public void onViewAttachedToWindow(View view) {
            start();
        }

        @Override public void onViewDetachedFromWindow(View view) {
            if (request != null) {
                request.dispose();
                request = null;
            }
            attempted = false;
        }
    }
}
