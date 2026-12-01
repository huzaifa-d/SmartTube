package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.app.Activity;

import com.liskovsoft.sharedutils.helpers.Helpers;

import org.junit.Test;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28})
public class PlayerAppearanceMigrationTest {
    @Before public void resetProfileSingletons() {
        ReflectionHelpers.setStaticField(AppPrefs.class, "sInstance", null);
        ReflectionHelpers.setStaticField(PlayerData.class, "sInstance", null);
    }

    @Test
    public void eachProfileMigratesOnceWithoutOverwritingLaterCustomization() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        AppPrefs prefs = AppPrefs.instance(activity);
        prefs.enableMultiProfiles(true);
        select(prefs, "A");
        seed(prefs, .6f);
        select(prefs, "B");
        seed(prefs, .8f);
        select(prefs, "A");
        assertEquals(.6f, Helpers.parseFloat(Helpers.splitData(
                prefs.getProfileData("video_player_data")), 40, 1f), .001f);
        PlayerData data = PlayerData.instance(activity);
        assertMigrated(data, .6f);
        data.setUiHideTimeoutSec(5);
        data.setSubtitleStyle(data.getSubtitleStyles().get(0));
        data.setSubtitleScale(1.2f);
        data.persistNow();
        shadowOf(activity.getMainLooper()).idle();
        select(prefs, "B");
        data.onProfileChanged();
        assertMigrated(data, .8f);
        select(prefs, "A");
        data.onProfileChanged();
        assertEquals(5, data.getUiHideTimeoutSec());
        assertSame(data.getSubtitleStyles().get(0), data.getSubtitleStyle());
        assertEquals(1.2f, data.getSubtitleScale(), .001f);
        assertEquals(.6f, data.getPlayerVolume(), .001f);
    }

    private void assertMigrated(PlayerData data, float volume) {
        assertEquals(1, data.getUiHideTimeoutSec());
        assertSame(data.getSubtitleStyles().get(data.getSubtitleStyles().size() - 1),
                data.getSubtitleStyle());
        assertEquals(1f, data.getSubtitleScale(), .001f);
        assertEquals(volume, data.getPlayerVolume(), .001f);
        assertEquals("de", data.getAudioLanguage());
    }

    private void select(AppPrefs prefs, String name) {
        ReflectionHelpers.callInstanceMethod(prefs, "setProfileName",
                ReflectionHelpers.ClassParameter.from(String.class, name));
    }

    private void seed(AppPrefs prefs, float volume) {
        Object[] fields = new Object[63];
        fields[1] = 3;
        fields[13] = 4;
        fields[39] = 1.8f;
        fields[40] = volume;
        fields[52] = "de";
        prefs.setProfileData("video_player_data", Helpers.mergeData(fields));
    }
}
