package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.SignInService;
import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.service.SidebarService;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.AccountsData;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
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
                MediaGroup.TYPE_SETTINGS }) {
            int count = 0;
            for (Object object : sections) {
                BrowseSection section = (BrowseSection) object;
                if (section.getId() == id) {
                    count++;
                }
            }
            assertEquals("section " + id, 1, count);
        }
        assertEquals(before, new ArrayList<>(sidebar.getPinnedItems()));
        java.util.Map<?, ?> mappings = (java.util.Map<?, ?>) Helpers.getField(presenter, "mSectionsMapping");
        BrowseSection watchLater = (BrowseSection) mappings.get(BrowseSection.ID_WATCH_LATER);
        assertNotNull("Underlying saved Watch later destination is retained", watchLater);
        assertTrue(watchLater.isAuthOnly());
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

    @Test
    public void passwordGateRunsAfterRequiredDestinationsAndRelocksOnAccountChange() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        BrowsePresenter.unhold();
        BrowsePresenter presenter = BrowsePresenter.instance(context);
        MediaServiceManager manager = MediaServiceManager.instance();
        Field serviceField = MediaServiceManager.class.getDeclaredField("mSignInService");
        serviceField.setAccessible(true);
        Object originalService = serviceField.get(manager);
        YouTubeAccount account = new YouTubeAccount();
        Helpers.setField(account, "mName", "browse-lock-test");
        SignInService testService = (SignInService) Proxy.newProxyInstance(
                SignInService.class.getClassLoader(), new Class<?>[] { SignInService.class },
                (proxy, method, args) -> {
                    if ("getSelectedAccount".equals(method.getName())) {
                        return account;
                    }
                    throw new AssertionError("Unexpected sign-in call: " + method.getName());
                });
        AccountsData accounts = AccountsData.instance(context);
        try {
            serviceField.set(manager, testService);
            accounts.setAccountPassword("test-only");
            accounts.setPasswordAccepted(false);
            Method init = BrowsePresenter.class.getDeclaredMethod("initPinnedData");
            init.setAccessible(true);
            init.invoke(presenter);
            assertFalse(presenter.isCompactNavigationAvailable());
            List<?> locked = (List<?>) Helpers.getField(presenter, "mSections");
            assertEquals(1, locked.size());
            assertEquals(BrowseSection.TYPE_ERROR, ((BrowseSection) locked.get(0)).getType());

            accounts.setPasswordAccepted(true);
            init.invoke(presenter);
            assertTrue(presenter.isCompactNavigationAvailable());
            List<?> unlocked = (List<?>) Helpers.getField(presenter, "mSections");
            assertTrue(unlocked.size() >= 5);
            for (Object section : unlocked) {
                assertNotEquals(BrowseSection.TYPE_ERROR, ((BrowseSection) section).getType());
            }

            accounts.onAccountChanged(account);
            init.invoke(presenter);
            assertFalse(presenter.isCompactNavigationAvailable());
            assertEquals(1, ((List<?>) Helpers.getField(presenter, "mSections")).size());
        } finally {
            accounts.setAccountPassword(null);
            accounts.setPasswordAccepted(false);
            serviceField.set(manager, originalService);
            BrowsePresenter.unhold();
        }
    }
}
