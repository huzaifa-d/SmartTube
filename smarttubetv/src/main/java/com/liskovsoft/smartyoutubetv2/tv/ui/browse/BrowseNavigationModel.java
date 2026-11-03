package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class BrowseNavigationModel {
    public enum Item {
        SEARCH, HOME, SUBSCRIPTIONS, HISTORY, PLAYLISTS, SETTINGS;

        public boolean isDestination() {
            return this != SEARCH;
        }
    }

    private static final List<Item> ROOTS = Collections.unmodifiableList(
            Arrays.asList(Item.SEARCH, Item.HOME, Item.SUBSCRIPTIONS,
                    Item.HISTORY, Item.PLAYLISTS, Item.SETTINGS));
    private boolean mRailFocused;
    private Item mSelected = Item.HOME;
    private Item mFocused = Item.HOME;

    public List<Item> visibleItems() {
        return ROOTS;
    }

    public List<Item> railItems() {
        return ROOTS;
    }

    public void setRailFocused(boolean focused) {
        mRailFocused = focused;
    }

    public boolean isRailFocused() {
        return mRailFocused;
    }

    public Item selected() {
        return mSelected;
    }

    public Item focused() {
        return mFocused;
    }

    public void focus(Item item) {
        mFocused = item;
    }

    public void select(Item item) {
        if (item.isDestination()) {
            mSelected = item;
        }
    }

    public void reconcile(List<Item> available) {
        if (!available.contains(mSelected)) {
            mSelected = Item.HOME;
            mFocused = Item.HOME;
        }
    }
}
