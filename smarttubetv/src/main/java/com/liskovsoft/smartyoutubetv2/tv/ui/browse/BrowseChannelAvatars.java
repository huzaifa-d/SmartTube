package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.googleapi.service.YouTubeDataService;
import com.liskovsoft.googleapi.youtubedata3.impl.ItemMetadata;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;

/** TV tiles omit channel images: batch only attached, unique channels through the existing service. */
public final class BrowseChannelAvatars {
    interface Source {
        Observable<List<ItemMetadata>> load(String[] channels);
    }

    interface VideoSource {
        Observable<List<ItemMetadata>> load(String[] videos);
    }

    private static final String VIDEO_KEY = "video:";
    private static final String TAG = "BrowseChannelAvatars";
    private static final BrowseChannelAvatars INSTANCE = new BrowseChannelAvatars(
            YouTubeDataService::getChannelMetadata);
    private final Source mSource;
    private final VideoSource mVideoSource;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final LruCache<String, String> mCache = new LruCache<>(256);
    private final Map<String, Set<Binding>> mWaiting = new LinkedHashMap<>();
    private final Set<String> mActive = new LinkedHashSet<>();
    private Disposable mRequest;
    private final Runnable mFlush = this::flush;

    BrowseChannelAvatars(Source source) {
        this(source, YouTubeDataService::getVideoMetadata);
    }

    BrowseChannelAvatars(Source source, VideoSource videoSource) {
        mSource = source;
        mVideoSource = videoSource;
    }

    public static BrowseChannelAvatars instance() {
        return INSTANCE;
    }

    public void bind(ImageView view, String channel, String embeddedUrl) {
        bind(view, channel, embeddedUrl, null);
    }

    public void bind(ImageView view, String channel, String embeddedUrl, String videoId) {
        clear(view);
        String key = !TextUtils.isEmpty(channel) && channel.startsWith("UC") ? channel
                : !TextUtils.isEmpty(videoId) ? VIDEO_KEY + videoId : null;
        Binding binding = new Binding(view, key, embeddedUrl);
        view.setTag(R.id.browse_author_binding, binding);
        view.addOnAttachStateChangeListener(binding);
        view.setImageResource(R.drawable.browse_title_account);
        if (view.getWindowToken() != null) {
            binding.onViewAttachedToWindow(view);
        }
    }

    public void clear(ImageView view) {
        Binding binding = (Binding) view.getTag(R.id.browse_author_binding);
        if (binding != null) {
            binding.onViewDetachedFromWindow(view);
            view.removeOnAttachStateChangeListener(binding);
            view.setTag(R.id.browse_author_binding, null);
        }
        Glide.with(view.getContext().getApplicationContext()).clear(view);
        view.setImageResource(R.drawable.browse_title_account);
    }

    private void schedule() {
        mHandler.removeCallbacks(mFlush);
        if (!mWaiting.isEmpty() && mRequest == null) {
            mHandler.postDelayed(mFlush, 32);
        }
    }

    private void flush() {
        if (mRequest != null || mWaiting.isEmpty()) {
            return;
        }
        for (String channel : mWaiting.keySet()) {
            mActive.add(channel);
            if (mActive.size() == 50) {
                break;
            }
        }
        // Set a sentinel before subscribing: cached service results may complete synchronously.
        mRequest = io.reactivex.disposables.Disposables.empty();
        Disposable request = loadImages(new ArrayList<>(mActive))
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(images -> {
                    for (Map.Entry<String, String> image : images.entrySet()) {
                        mCache.put(image.getKey(), image.getValue());
                    }
                }, error -> {
                    Log.e(TAG, "Channel image lookup failed (%s)", error.getClass().getSimpleName());
                    finish(true);
                }, () -> finish(false));
        if (mRequest != null) {
            mRequest = request;
        } else {
            request.dispose();
        }
    }

    private Observable<Map<String, String>> loadImages(List<String> keys) {
        List<String> videos = new ArrayList<>();
        Map<String, String> channels = new LinkedHashMap<>();
        for (String key : keys) {
            if (key.startsWith(VIDEO_KEY)) {
                videos.add(key.substring(VIDEO_KEY.length()));
            } else {
                channels.put(key, key);
            }
        }
        Observable<List<ItemMetadata>> resolved = videos.isEmpty()
                ? Observable.just(java.util.Collections.emptyList())
                : mVideoSource.load(videos.toArray(new String[0]))
                        .switchIfEmpty(Observable.error(
                                new IllegalStateException("Video metadata service returned no response")));
        return resolved.flatMap(items -> {
            for (ItemMetadata item : items) {
                if (item != null && videos.contains(item.getVideoId())
                        && !TextUtils.isEmpty(item.getChannelId())
                        && item.getChannelId().startsWith("UC")) {
                    channels.put(VIDEO_KEY + item.getVideoId(), item.getChannelId());
                }
            }
            if (channels.isEmpty()) {
                return Observable.just(java.util.Collections.<String, String>emptyMap());
            }
            Set<String> ids = new LinkedHashSet<>(channels.values());
            Set<String> missing = new LinkedHashSet<>();
            for (String id : ids) {
                if (mCache.get(id) == null) {
                    missing.add(id);
                }
            }
            Observable<List<ItemMetadata>> loaded = missing.isEmpty()
                    ? Observable.just(java.util.Collections.emptyList())
                    : mSource.load(missing.toArray(new String[0]))
                            .switchIfEmpty(Observable.error(
                                    new IllegalStateException("Channel metadata service returned no response")));
            return loaded.map(images -> {
                Map<String, String> urls = new LinkedHashMap<>();
                for (String id : ids) {
                    String cached = mCache.get(id);
                    if (cached != null) {
                        urls.put(id, cached);
                    }
                }
                for (ItemMetadata image : images) {
                    if (image != null && ids.contains(image.getChannelId())) {
                        urls.put(image.getChannelId(), image.getCardImageUrl() != null
                                ? image.getCardImageUrl() : "");
                    }
                }
                Map<String, String> result = new LinkedHashMap<>();
                for (Map.Entry<String, String> channel : channels.entrySet()) {
                    String url = urls.get(channel.getValue());
                    if (url != null) {
                        result.put(channel.getKey(), url);
                        result.put(channel.getValue(), url);
                    }
                }
                return result;
            });
        });
    }

    private void finish(boolean failed) {
        for (String channel : new ArrayList<>(mActive)) {
            String url = mCache.get(channel);
            if (url == null) {
                url = "";
                if (!failed) {
                    mCache.put(channel, url);
                }
                Log.d(TAG, "Channel image unavailable; using standard account placeholder");
            }
            Set<Binding> bindings = mWaiting.remove(channel);
            if (bindings != null) {
                for (Binding binding : bindings) {
                    binding.show(url);
                }
            }
        }
        mActive.clear();
        mRequest = null;
        schedule();
    }

    private final class Binding implements View.OnAttachStateChangeListener {
        private final ImageView view;
        private final String channel;
        private final String embedded;

        Binding(ImageView view, String channel, String embedded) {
            this.view = view;
            this.channel = channel;
            this.embedded = embedded;
        }

        @Override public void onViewAttachedToWindow(View ignored) {
            if (!TextUtils.isEmpty(embedded)) {
                if (!TextUtils.isEmpty(channel)) {
                    mCache.put(channel, embedded);
                }
                show(embedded);
            } else if (!TextUtils.isEmpty(channel) && mCache.get(channel) != null) {
                show(mCache.get(channel));
            } else if (!TextUtils.isEmpty(channel)) {
                Set<Binding> bindings = mWaiting.get(channel);
                if (bindings == null) {
                    bindings = new LinkedHashSet<>();
                    mWaiting.put(channel, bindings);
                }
                bindings.add(this);
                schedule();
            } else {
                Log.d(TAG, "No channel image or channel id; using standard account placeholder");
            }
        }

        void show(String url) {
            if (view.getTag(R.id.browse_author_binding) != this) {
                return;
            }
            Glide.with(view.getContext())
                    .load(TextUtils.isEmpty(url) ? null : url)
                    .apply(ViewUtil.glideOptions())
                    .circleCrop()
                    .placeholder(R.drawable.browse_title_account)
                    .fallback(R.drawable.browse_title_account)
                    .error(R.drawable.browse_title_account)
                    .listener(new RequestListener<android.graphics.drawable.Drawable>() {
                        @Override public boolean onLoadFailed(GlideException e, Object model,
                                Target<android.graphics.drawable.Drawable> target, boolean first) {
                            Log.e(TAG, "Channel avatar image load failed");
                            return false;
                        }
                        @Override public boolean onResourceReady(android.graphics.drawable.Drawable image,
                                Object model, Target<android.graphics.drawable.Drawable> target,
                                DataSource source, boolean first) {
                            return false;
                        }
                    })
                    .into(view);
        }

        @Override public void onViewDetachedFromWindow(View ignored) {
            Set<Binding> bindings = mWaiting.get(channel);
            if (bindings != null) {
                bindings.remove(this);
                if (bindings.isEmpty()) {
                    mWaiting.remove(channel);
                }
            }
            boolean activeNeeded = false;
            for (String active : mActive) {
                activeNeeded |= mWaiting.containsKey(active);
            }
            if (!activeNeeded && mRequest != null) {
                mRequest.dispose();
                mRequest = null;
                mActive.clear();
            }
            Glide.with(view.getContext().getApplicationContext()).clear(view);
            schedule();
        }
    }
}
