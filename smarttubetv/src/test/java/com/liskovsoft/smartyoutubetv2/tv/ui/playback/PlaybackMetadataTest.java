package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

import android.app.Activity;
import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class PlaybackMetadataTest {
    @Test
    public void likesRemainVisibleButDislikeCountsDoNot() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        PlaybackFragment fragment = new PlaybackFragment() {
            @Override public Context getContext() { return activity; }
        };
        Video video = new Video();
        video.secondTitle = "Channel";
        video.likeCount = "123 likes";
        video.dislikeCount = "987 dislikes";
        CharSequence text = ReflectionHelpers.callInstanceMethod(fragment, "createSubtitle",
                ReflectionHelpers.ClassParameter.from(Video.class, video));
        assertTrue(text.toString().contains("123 likes"));
        assertFalse(text.toString().contains("987 dislikes"));
    }
}
