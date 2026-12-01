package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.graphics.Rect;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ActionMode;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.KeyboardShortcutGroup;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.SearchEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import androidx.annotation.RequiresApi;

import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.R;

import java.util.ArrayList;
import java.util.List;

public final class NavigationSound {
    public interface KeyDispatcher {
        boolean dispatch(KeyEvent event);
    }

    private static final String TAG = NavigationSound.class.getSimpleName();
    private static NavigationSound sInstance;
    private final Context mContext;
    private final SoundPool mPool;
    private final int mSample;
    private boolean mLoaded;
    private int mStream;
    private int mDispatchDepth;

    @SuppressWarnings("deprecation")
    NavigationSound(Context context) {
        mContext = context.getApplicationContext();
        mPool = new SoundPool(1, AudioManager.STREAM_SYSTEM, 0);
        mPool.setOnLoadCompleteListener((pool, sample, status) -> {
            mLoaded = status == 0;
            if (!mLoaded) {
                Log.e(TAG, "Navigation sound failed to load: %s", status);
            }
        });
        mSample = mPool.load(mContext, R.raw.navigation, 1);
        if (mSample == 0) {
            Log.e(TAG, "Navigation sound could not be loaded");
        }
    }

    public static NavigationSound instance(Context context) {
        if (sInstance == null) {
            sInstance = new NavigationSound(context);
        }
        return sInstance;
    }

    public static void install(Window window) {
        if (!(window.getCallback() instanceof SoundCallback)) {
            window.setCallback(new SoundCallback(window));
        }
    }

    public static void install(Application application) {
        instance(application);
        application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityResumed(Activity activity) {
                install(activity.getWindow());
            }

            @Override public void onActivityCreated(Activity activity, Bundle state) { }
            @Override public void onActivityStarted(Activity activity) { }
            @Override public void onActivityPaused(Activity activity) { }
            @Override public void onActivityStopped(Activity activity) { }
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
            @Override public void onActivityDestroyed(Activity activity) { }
        });
    }

    public boolean dispatch(View root, KeyEvent event, KeyDispatcher delegate) {
        int direction = direction(event.getKeyCode());
        if (event.getAction() != KeyEvent.ACTION_DOWN || direction == 0 || mDispatchDepth != 0) {
            return delegate.dispatch(event);
        }
        mDispatchDepth++;
        List<View> muted = new ArrayList<>();
        try {
            muteNativeFeedback(root, muted);
            play();
            boolean handled = delegate.dispatch(event);
            if (!handled && event.hasNoModifiers()) {
                moveFocus(root, direction);
            }
            // Handle fallback here so ViewRootImpl does not add its own directional click.
            return handled || event.hasNoModifiers();
        } finally {
            for (View view : muted) {
                view.setSoundEffectsEnabled(true);
            }
            mDispatchDepth--;
        }
    }

    private void play() {
        if (!mLoaded || Settings.System.getInt(mContext.getContentResolver(),
                Settings.System.SOUND_EFFECTS_ENABLED, 1) == 0) {
            return;
        }
        if (mStream != 0) {
            mPool.stop(mStream);
        }
        mStream = mPool.play(mSample, 1f, 1f, 1, 0, 1f);
        if (mStream == 0) {
            Log.e(TAG, "Navigation sound could not be played");
        }
    }

    private static int direction(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return View.FOCUS_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return View.FOCUS_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return View.FOCUS_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return View.FOCUS_RIGHT;
            default: return 0;
        }
    }

    private static void muteNativeFeedback(View view, List<View> muted) {
        if (view.isSoundEffectsEnabled()) {
            muted.add(view);
            view.setSoundEffectsEnabled(false);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                muteNativeFeedback(group.getChildAt(i), muted);
            }
        }
    }

    private static void moveFocus(View root, int direction) {
        View focused = root.findFocus();
        if (focused == null) {
            if (root instanceof ViewGroup) {
                View next = FocusFinder.getInstance().findNextFocus((ViewGroup) root, null, direction);
                if (next != null) {
                    next.requestFocus(direction);
                }
            }
            return;
        }
        View next = focused.focusSearch(direction);
        if (next != null && next != focused) {
            Rect previous = new Rect();
            focused.getFocusedRect(previous);
            if (root instanceof ViewGroup) {
                ((ViewGroup) root).offsetDescendantRectToMyCoords(focused, previous);
                ((ViewGroup) root).offsetRectIntoDescendantCoords(next, previous);
            }
            if (next.requestFocus(direction, previous)) {
                return;
            }
        }
        root.dispatchUnhandledMove(focused, direction);
    }

    private static final class SoundCallback implements Window.Callback {
        private final Window.Callback mDelegate;
        private final Window mWindow;
        private final NavigationSound mSound;

        SoundCallback(Window window) {
            mDelegate = window.getCallback();
            mWindow = window;
            mSound = instance(window.getContext());
        }

        @Override
        public boolean dispatchKeyEvent(KeyEvent event) {
            return mSound.dispatch(mWindow.getDecorView(), event, mDelegate::dispatchKeyEvent);
        }

        @Override
        public boolean dispatchKeyShortcutEvent(KeyEvent event) {
            return mDelegate.dispatchKeyShortcutEvent(event);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            return mDelegate.dispatchTouchEvent(event);
        }

        @Override
        public boolean dispatchTrackballEvent(MotionEvent event) {
            return mDelegate.dispatchTrackballEvent(event);
        }

        @Override
        public boolean dispatchGenericMotionEvent(MotionEvent event) {
            return mDelegate.dispatchGenericMotionEvent(event);
        }

        @Override
        public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent event) {
            return mDelegate.dispatchPopulateAccessibilityEvent(event);
        }

        @Override
        public View onCreatePanelView(int featureId) {
            return mDelegate.onCreatePanelView(featureId);
        }

        @Override
        public boolean onCreatePanelMenu(int featureId, Menu menu) {
            return mDelegate.onCreatePanelMenu(featureId, menu);
        }

        @Override
        public boolean onPreparePanel(int featureId, View view, Menu menu) {
            return mDelegate.onPreparePanel(featureId, view, menu);
        }

        @Override
        public boolean onMenuOpened(int featureId, Menu menu) {
            return mDelegate.onMenuOpened(featureId, menu);
        }

        @Override
        public boolean onMenuItemSelected(int featureId, MenuItem item) {
            return mDelegate.onMenuItemSelected(featureId, item);
        }

        @Override
        public void onWindowAttributesChanged(WindowManager.LayoutParams attributes) {
            mDelegate.onWindowAttributesChanged(attributes);
        }

        @Override
        public void onContentChanged() {
            mDelegate.onContentChanged();
        }

        @Override
        public void onWindowFocusChanged(boolean hasFocus) {
            mDelegate.onWindowFocusChanged(hasFocus);
        }

        @Override
        public void onAttachedToWindow() {
            mDelegate.onAttachedToWindow();
        }

        @Override
        public void onDetachedFromWindow() {
            mDelegate.onDetachedFromWindow();
        }

        @Override
        public void onPanelClosed(int featureId, Menu menu) {
            mDelegate.onPanelClosed(featureId, menu);
        }

        @Override
        public boolean onSearchRequested() {
            return mDelegate.onSearchRequested();
        }

        @RequiresApi(23)
        @Override
        public boolean onSearchRequested(SearchEvent event) {
            return mDelegate.onSearchRequested(event);
        }

        @Override
        public ActionMode onWindowStartingActionMode(ActionMode.Callback callback) {
            return mDelegate.onWindowStartingActionMode(callback);
        }

        @RequiresApi(23)
        @Override
        public ActionMode onWindowStartingActionMode(ActionMode.Callback callback, int type) {
            return mDelegate.onWindowStartingActionMode(callback, type);
        }

        @Override
        public void onActionModeStarted(ActionMode mode) {
            mDelegate.onActionModeStarted(mode);
        }

        @Override
        public void onActionModeFinished(ActionMode mode) {
            mDelegate.onActionModeFinished(mode);
        }

        @RequiresApi(24)
        @Override
        public void onProvideKeyboardShortcuts(List<KeyboardShortcutGroup> groups, Menu menu, int deviceId) {
            mDelegate.onProvideKeyboardShortcuts(groups, menu, deviceId);
        }

        @RequiresApi(26)
        @Override
        public void onPointerCaptureChanged(boolean hasCapture) {
            mDelegate.onPointerCaptureChanged(hasCapture);
        }
    }
}
