package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel.Item.*;
import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class BrowseNavigationRoutingTest {
    @Test
    public void destinationIdsMatchExistingContentRoutes() {
        assertEquals(MediaGroup.TYPE_HOME, BrowseFragment.destinationId(HOME));
        assertEquals(MediaGroup.TYPE_SUBSCRIPTIONS, BrowseFragment.destinationId(SUBSCRIPTIONS));
        assertEquals(MediaGroup.TYPE_HISTORY, BrowseFragment.destinationId(HISTORY));
        assertEquals(MediaGroup.TYPE_USER_PLAYLISTS, BrowseFragment.destinationId(PLAYLISTS));
        assertEquals(BrowseSection.ID_WATCH_LATER, BrowseFragment.destinationId(WATCH_LATER));
        assertEquals(MediaGroup.TYPE_SETTINGS, BrowseFragment.destinationId(SETTINGS));
    }

    @Test(expected = IllegalArgumentException.class)
    public void searchIsNotAContentRow() {
        BrowseFragment.destinationId(SEARCH);
    }

    @Test(expected = IllegalArgumentException.class)
    public void youIsNotAContentRow() {
        BrowseFragment.destinationId(YOU);
    }
}
