package com.liskovsoft.smartyoutubetv2.common.utils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class PasswordMatchTest {
    @Test
    public void acceptsOnlyTheConfiguredPassword() {
        assertTrue(Utils.passwordMatch("MyPassword", "MyPassword"));
        assertFalse(Utils.passwordMatch("MyPassword", "mypassword"));
        assertFalse(Utils.passwordMatch("MyPassword", "incorrect"));
        assertFalse(Utils.passwordMatch("MyPassword", ""));
        assertFalse(Utils.passwordMatch("MyPassword", null));
    }

    @Test
    public void rejectsFormerUniversalPassword() {
        assertFalse(Utils.passwordMatch("MyPassword", "smarttube"));
        assertFalse(Utils.passwordMatch("MyPassword", "SMARTTUBE"));
        assertFalse(Utils.passwordMatch("", "smarttube"));
    }

    @Test
    public void permitsAccessWhenNoPasswordIsConfigured() {
        assertTrue(Utils.passwordMatch(null, null));
        assertTrue(Utils.passwordMatch(null, ""));
        assertTrue(Utils.passwordMatch(null, "anything"));
    }

    @Test
    public void emptyConfiguredPasswordStillRequiresExactMatch() {
        assertTrue(Utils.passwordMatch("", ""));
        assertFalse(Utils.passwordMatch("", null));
        assertFalse(Utils.passwordMatch("", "incorrect"));
    }

    @Test
    public void formerOverrideCanOnlyBeUsedIfItIsTheActualPassword() {
        assertTrue(Utils.passwordMatch("smarttube", "smarttube"));
        assertFalse(Utils.passwordMatch("smarttube", "SMARTTUBE"));
    }
}
