package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class CompactBrowseSectionsTest {
    @Test
    public void mandatorySectionsDoNotOverwriteStoredPins() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        SidebarService sidebar = SidebarService.instance(context);
        List<Object> before = new ArrayList<>(sidebar.getPinnedItems());
        BrowsePresenter.unhold();
        BrowsePresenter presenter = BrowsePresenter.instance(context);
        Method init = BrowsePresenter.class.getDeclaredMethod("initPinnedSections");
        init.setAccessible(true);
        init.invoke(presenter);
        List<?> sections = (List<?>) Helpers.getField(presenter, "mSections");
        for (int id : new int[] { MediaGroup.TYPE_HOME, MediaGroup.TYPE_SUBSCRIPTIONS,
                MediaGroup.TYPE_HISTORY, MediaGroup.TYPE_USER_PLAYLISTS,
                MediaGroup.TYPE_SETTINGS, BrowseSection.ID_WATCH_LATER }) {
            int count = 0;
            for (Object object : sections) {
                BrowseSection section = (BrowseSection) object;
                if (section.getId() == id) {
                    count++;
                    if (id == BrowseSection.ID_WATCH_LATER) {
                        assertTrue(section.isAuthOnly());
                    }
                }
            }
            assertEquals("section " + id, 1, count);
        }
        assertEquals(before, new ArrayList<>(sidebar.getPinnedItems()));
        int size = sections.size();
        init.invoke(presenter);
        assertEquals(size, ((List<?>) Helpers.getField(presenter, "mSections")).size());
        assertEquals(before, new ArrayList<>(sidebar.getPinnedItems()));
        BrowsePresenter.unhold();
    }

    @Test
    public void watchLaterIdDoesNotCollideWithCoreDestinations() {
        assertEquals(23, BrowseSection.ID_WATCH_LATER);
        assertNotEquals(MediaGroup.TYPE_BLOCKED_CHANNELS, BrowseSection.ID_WATCH_LATER);
    }
}
