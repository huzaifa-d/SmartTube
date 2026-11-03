package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.app.Activity;
import android.content.Context;

import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.RowsSupportFragment;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.PageRow;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Method;

import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel.Item.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class BrowseNavigationRoutingTest {
    @Test
    public void destinationIdsMatchExistingContentRoutes() {
        assertEquals(MediaGroup.TYPE_HOME, BrowseFragment.destinationId(HOME));
        assertEquals(MediaGroup.TYPE_SUBSCRIPTIONS, BrowseFragment.destinationId(SUBSCRIPTIONS));
        assertEquals(MediaGroup.TYPE_HISTORY, BrowseFragment.destinationId(HISTORY));
        assertEquals(MediaGroup.TYPE_USER_PLAYLISTS, BrowseFragment.destinationId(PLAYLISTS));
        assertEquals(MediaGroup.TYPE_SETTINGS, BrowseFragment.destinationId(SETTINGS));
    }

    @Test(expected = IllegalArgumentException.class)
    public void searchIsNotAContentRow() {
        BrowseFragment.destinationId(SEARCH);
    }

    @Test
    public void onlySearchIsNotANativeDestination() {
        int destinations = 0;
        for (BrowseNavigationModel.Item item : BrowseNavigationModel.Item.values()) {
            if (item.isDestination()) {
                assertTrue(BrowseFragment.destinationId(item) >= 0);
                destinations++;
            }
        }
        assertEquals(5, destinations);
    }

    @Test
    public void hiddenNativeHeadersStillRoutePageRowsThroughTheirFactory() throws Exception {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        activity.setTheme(R.style.App_Theme_Leanback_Browse);
        BrowseFragment fragment = new BrowseFragment() {
            @Override
            public Context getContext() {
                return activity;
            }

            @Override
            public void updateBadge() {
            }
        };
        Method setup = BrowseFragment.class.getDeclaredMethod("setupUi");
        setup.setAccessible(true);
        setup.invoke(fragment);
        PageRow home = new PageRow(new HeaderItem(MediaGroup.TYPE_HOME, "Home"));
        ArrayObjectAdapter adapter = new ArrayObjectAdapter(new ListRowPresenter());
        adapter.add(home);
        boolean[] routed = {false};
        fragment.getMainFragmentRegistry().registerFragment(PageRow.class,
                new BrowseSupportFragment.FragmentFactory<RowsSupportFragment>() {
                    @Override
                    public RowsSupportFragment createFragment(Object row) {
                        assertSame(home, row);
                        routed[0] = true;
                        return new RowsSupportFragment();
                    }
                });
        Method create = BrowseSupportFragment.class.getDeclaredMethod(
                "createMainFragment", ObjectAdapter.class, int.class);
        create.setAccessible(true);
        create.invoke(fragment, adapter, 0);
        assertTrue("Home must use the PageRow factory, not an empty default rows fragment", routed[0]);
        assertFalse(fragment.isShowingHeaders());
    }
}
