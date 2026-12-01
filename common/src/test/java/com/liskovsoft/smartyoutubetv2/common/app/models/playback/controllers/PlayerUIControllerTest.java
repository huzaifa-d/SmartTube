package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import android.app.Activity;
import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.lang.reflect.Proxy;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class PlayerUIControllerTest {
    @Test
    public void playingAndPausedControlsHideAfterOneIdleSecond() {
        for (boolean playing : new boolean[]{true, false}) {
            Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
            AtomicInteger hides = new AtomicInteger();
            PlayerUIController controller = controller(activity, playing, true, true, hides);
            assertEquals(1, PlayerData.instance(activity).getUiHideTimeoutSec());
            controller.onControlsShown(true);
            shadowOf(activity.getMainLooper()).idleFor(999, TimeUnit.MILLISECONDS);
            assertEquals(0, hides.get());
            shadowOf(activity.getMainLooper()).idleFor(1, TimeUnit.MILLISECONDS);
            assertEquals(1, hides.get());
            controller.onEngineReleased();
        }
    }

    @Test
    public void freshInputRestartsTheIdleDelayAndSuggestionsStayVisible() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        AtomicInteger hides = new AtomicInteger();
        PlayerUIController controller = controller(activity, false, true, true, hides);
        controller.onControlsShown(true);
        shadowOf(activity.getMainLooper()).idleFor(700, TimeUnit.MILLISECONDS);
        controller.onControlsShown(true);
        shadowOf(activity.getMainLooper()).idleFor(700, TimeUnit.MILLISECONDS);
        assertEquals(0, hides.get());
        shadowOf(activity.getMainLooper()).idleFor(300, TimeUnit.MILLISECONDS);
        assertEquals(1, hides.get());
        controller.onEngineReleased();
        hides.set(0);
        controller = controller(activity, false, true, false, hides);
        controller.onControlsShown(true);
        shadowOf(activity.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS);
        assertEquals(0, hides.get());
        controller.onEngineReleased();
    }

    @Test
    public void absentMediaDoesNotDismissLoadingControls() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        AtomicInteger hides = new AtomicInteger();
        PlayerUIController controller = controller(activity, false, false, true, hides);
        controller.onControlsShown(true);
        shadowOf(activity.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS);
        assertEquals(0, hides.get());
        controller.onEngineReleased();
    }

    private PlayerUIController controller(Activity activity, boolean playing, boolean media,
            boolean controls, AtomicInteger hides) {
        PlaybackView player = (PlaybackView) Proxy.newProxyInstance(PlaybackView.class.getClassLoader(),
                new Class<?>[]{PlaybackView.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isPlaying": return playing;
                        case "getPlayWhenReady": return playing;
                        case "containsMedia": return media;
                        case "isControlsShown": return controls;
                        case "showOverlay":
                            if (Boolean.FALSE.equals(args[0])) hides.incrementAndGet();
                            return null;
                        default:
                            Class<?> type = method.getReturnType();
                            if (type == boolean.class) return false;
                            if (type == int.class) return 0;
                            if (type == long.class) return 0L;
                            if (type == float.class) return 0f;
                            if (type == double.class) return 0d;
                            return null;
                    }
                });
        PlayerUIController controller = new PlayerUIController() {
            @Override public PlaybackView getPlayer() { return player; }
            @Override public Context getContext() { return activity; }
        };
        ReflectionHelpers.setField(controller, "mEngineReady", true);
        return controller;
    }
}
