package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import org.junit.Test;
import java.util.Arrays;
import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel.Item.*;
import static org.junit.Assert.*;

public class BrowseNavigationModelTest {
    @Test
    public void sixRootsStayInApprovedOrderRegardlessOfRailFocus() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        for (boolean focused : new boolean[]{false, true, false}) {
            model.setRailFocused(focused);
            assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, HISTORY, PLAYLISTS, SETTINGS),
                    model.railItems());
            assertEquals(model.railItems(), model.visibleItems());
        }
        assertEquals(6, BrowseNavigationModel.Item.values().length);
    }

    @Test
    public void historyAndPlaylistsAreDirectDestinationsWithPersistentSelection() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        for (BrowseNavigationModel.Item item : Arrays.asList(HISTORY, PLAYLISTS)) {
            model.select(item);
            model.focus(item);
            model.setRailFocused(false);
            assertEquals(item, model.focused());
            assertEquals(item, model.selected());
            assertTrue(item.isDestination());
        }
    }

    @Test
    public void unavailableDestinationFallsBackToHome() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.select(HISTORY);
        model.reconcile(Arrays.asList(HOME, SUBSCRIPTIONS, SETTINGS));
        assertEquals(HOME, model.selected());
        assertEquals(HOME, model.focused());
    }

    @Test
    public void searchCannotBecomeContentDestination() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.select(SEARCH);
        assertEquals(HOME, model.selected());
    }
}
