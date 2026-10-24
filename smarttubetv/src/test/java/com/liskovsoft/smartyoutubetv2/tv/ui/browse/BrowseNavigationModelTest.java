package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import org.junit.Test;

import java.util.Arrays;

import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseNavigationModel.Item.*;
import static org.junit.Assert.*;

public class BrowseNavigationModelTest {
    @Test
    public void collapsedOrderHasOnlyFiveEntries() {
        assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, YOU, SETTINGS),
                new BrowseNavigationModel().visibleItems());
    }

    @Test
    public void youExpandsInPlaceWithoutSelectingContent() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.toggleYou();
        assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, YOU,
                HISTORY, PLAYLISTS, WATCH_LATER, SETTINGS), model.visibleItems());
        assertEquals(HOME, model.selected());
    }

    @Test
    public void collapsingChildMovesFocusToYouButPreservesContent() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.toggleYou();
        model.select(HISTORY);
        model.focus(HISTORY);
        model.toggleYou();
        assertEquals(YOU, model.focused());
        assertEquals(HISTORY, model.selected());
        assertFalse(model.isYouExpanded());
    }

    @Test
    public void compactRailHidesChildrenWithoutLosingExpansion() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.toggleYou();
        model.setRailFocused(false);
        assertEquals(Arrays.asList(SEARCH, HOME, SUBSCRIPTIONS, YOU, SETTINGS),
                model.railItems());
        assertTrue(model.isYouExpanded());
        model.setRailFocused(true);
        assertEquals(8, model.railItems().size());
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
    public void actionsCannotBecomeContentDestinations() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        model.select(SEARCH);
        model.select(YOU);
        assertEquals(HOME, model.selected());
    }

    @Test
    public void newSessionStartsCollapsedOnHome() {
        BrowseNavigationModel model = new BrowseNavigationModel();
        assertFalse(model.isYouExpanded());
        assertEquals(HOME, model.selected());
    }
}
