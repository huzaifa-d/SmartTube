package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class BrowseNavigationModel {
    public enum Item {
        SEARCH, HOME, SUBSCRIPTIONS, YOU, HISTORY, PLAYLISTS, WATCH_LATER, SETTINGS;

        public boolean isChild() {
            return this == HISTORY || this == PLAYLISTS || this == WATCH_LATER;
        }

        public boolean isDestination() {
            return this != SEARCH && this != YOU;
        }
    }

    private static final List<Item> ROOTS = Collections.unmodifiableList(
            Arrays.asList(Item.SEARCH, Item.HOME, Item.SUBSCRIPTIONS, Item.YOU, Item.SETTINGS));
    private static final List<Item> EXPANDED = Collections.unmodifiableList(
            Arrays.asList(Item.SEARCH, Item.HOME, Item.SUBSCRIPTIONS, Item.YOU,
                    Item.HISTORY, Item.PLAYLISTS, Item.WATCH_LATER, Item.SETTINGS));
    private boolean mYouExpanded;
    private boolean mRailFocused;
    private Item mSelected = Item.HOME;
    private Item mFocused = Item.HOME;

    public List<Item> visibleItems() {
        return mYouExpanded ? EXPANDED : ROOTS;
    }

    public List<Item> railItems() {
        return mRailFocused ? visibleItems() : ROOTS;
    }

    public void toggleYou() {
        mYouExpanded = !mYouExpanded;
        if (!mYouExpanded && mFocused.isChild()) {
            mFocused = Item.YOU;
        }
    }

    public boolean isYouExpanded() {
        return mYouExpanded;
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
        mFocused = item.isChild() && !mYouExpanded ? Item.YOU : item;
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
