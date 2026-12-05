package com.example.flymestatusbarsizer.feature.statusbar;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

public final class StatusBarTapHooks {
    private static final String TAG = "StatusBarTapHooks";
    private static final int DOUBLE_TAP_TIMEOUT = ViewConfiguration.getDoubleTapTimeout();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final WeakHashMap<View, Gesture> GESTURES = new WeakHashMap<>();

    private StatusBarTapHooks() {}

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> type = Class.forName(
                    "com.android.systemui.statusbar.phone.PhoneStatusBarView", false, loader);
            Binding binding = new Binding(type.getDeclaredField("mScrollBackEnabled"),
                    type.getDeclaredField("mScrollTriggered"), type.getDeclaredMethod("doScrollBack"));
            module.deoptimize(type.getDeclaredMethod("onTouchEvent", MotionEvent.class));
            module.intercept(type.getDeclaredMethod("scrollBack", MotionEvent.class), chain -> {
                View view = (View) chain.getThisObject();
                MotionEvent event = (MotionEvent) chain.getArg(0);
                Gesture gesture = GESTURES.get(view);
                ModuleConfig config = ModuleConfig.load(view.getContext());
                if (!config.enabled || !config.statusBarDoubleTapLockEnabled) {
                    if (gesture != null) {
                        gesture.disable();
                    }
                    return chain.proceed();
                }
                if (gesture == null && event.getActionMasked() == MotionEvent.ACTION_DOWN
                        && isUnlockedStatusBar(view)) {
                    gesture = new Gesture(view, binding);
                    GESTURES.put(view, gesture);
                    view.addOnAttachStateChangeListener(gesture);
                }
                if (gesture != null && gesture.handle(view, event)) {
                    return null;
                }
                return chain.proceed();
            });
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w(TAG, "Status bar double-tap lock unavailable", error);
        }
    }

    private static boolean isUnlockedStatusBar(View view) {
        Display display = view.getDisplay();
        return display != null && display.getDisplayId() == Display.DEFAULT_DISPLAY
                && !view.getContext().getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    private static boolean withinSlop(float dx, float dy, float slop) {
        return dx * dx + dy * dy <= slop * slop;
    }

    private record Binding(Field scrollBackEnabled, Field scrollTriggered, Method doScrollBack) {
        boolean wouldScrollBack(View view, MotionEvent event) throws IllegalAccessException {
            return (int) event.getRawY() <= view.getBottom()
                    && scrollBackEnabled.getBoolean(view) && scrollTriggered.getBoolean(view);
        }

        void scrollBack(View view) {
            try {
                if (isUnlockedStatusBar(view) && scrollBackEnabled.getBoolean(view)) {
                    doScrollBack.invoke(view);
                }
            } catch (ReflectiveOperationException error) {
                Log.w(TAG, "Cannot scroll back", error);
            }
        }
    }

    private record Tap(long upTime, float x, float y, Runnable scrollBack) {
        boolean matches(MotionEvent event, int slop) {
            long elapsed = event.getEventTime() - upTime;
            return elapsed >= 0 && elapsed <= DOUBLE_TAP_TIMEOUT
                    && withinSlop(event.getRawX() - x, event.getRawY() - y, slop);
        }
    }

    private static final class Gesture implements View.OnAttachStateChangeListener {
        private final Binding binding;
        private final ViewConfiguration configuration;
        private final int[] location = new int[2];
        private boolean tracking;
        private float downX;
        private float downY;
        private Tap firstTap;
        private final Runnable finishFirstTap = () -> clearFirstTap(true);

        Gesture(View view, Binding binding) {
            this.binding = binding;
            configuration = ViewConfiguration.get(view.getContext());
        }

        boolean handle(View view, MotionEvent event) throws IllegalAccessException {
            Context context = view.getContext();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    tracking = isUnlockedStatusBar(view) && isInsideStatusBar(view, event);
                    downX = event.getRawX();
                    downY = event.getRawY();
                    if (firstTap != null && (!tracking
                            || !firstTap.matches(event, configuration.getScaledDoubleTapSlop()))) {
                        clearFirstTap(true);
                    }
                }
                case MotionEvent.ACTION_MOVE -> {
                    if (tracking && !isShortTap(event)) {
                        tracking = false;
                        clearFirstTap(true);
                    }
                }
                case MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                    tracking = false;
                    clearFirstTap(true);
                }
                case MotionEvent.ACTION_UP -> {
                    boolean tap = tracking && isShortTap(event) && isInsideStatusBar(view, event)
                            && isUnlockedStatusBar(view);
                    tracking = false;
                    if (!tap) {
                        clearFirstTap(true);
                        return false;
                    }
                    if (firstTap != null
                            && firstTap.matches(event, configuration.getScaledDoubleTapSlop())) {
                        clearFirstTap(false);
                        context.sendBroadcast(new Intent("SYSTEM_ACTION_LOCK_SCREEN")
                                        .setPackage(context.getPackageName())
                                        .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                                "com.android.systemui.permission.SELF");
                        return true;
                    }
                    clearFirstTap(true);
                    boolean deferScrollBack = binding.wouldScrollBack(view, event);
                    firstTap = new Tap(event.getEventTime(), event.getRawX(), event.getRawY(),
                            deferScrollBack ? () -> binding.scrollBack(view) : null);
                    MAIN.postAtTime(finishFirstTap, firstTap.upTime() + DOUBLE_TAP_TIMEOUT);
                    return deferScrollBack;
                }
            }
            return false;
        }

        private boolean isShortTap(MotionEvent event) {
            long duration = event.getEventTime() - event.getDownTime();
            return event.getPointerCount() == 1 && duration < ViewConfiguration.getLongPressTimeout()
                    && withinSlop(event.getRawX() - downX, event.getRawY() - downY,
                            configuration.getScaledTouchSlop());
        }

        private boolean isInsideStatusBar(View view, MotionEvent event) {
            view.getLocationOnScreen(location);
            float x = event.getRawX() - location[0];
            float y = event.getRawY() - location[1];
            return x >= 0 && x < view.getWidth() && y >= 0 && y < view.getHeight();
        }

        private void clearFirstTap(boolean scrollBack) {
            Tap tap = firstTap;
            if (tap == null) {
                return;
            }
            firstTap = null;
            MAIN.removeCallbacks(finishFirstTap);
            if (scrollBack && tap.scrollBack() != null) {
                tap.scrollBack().run();
            }
        }

        void disable() {
            tracking = false;
            clearFirstTap(true);
        }

        @Override
        public void onViewAttachedToWindow(View view) {}

        @Override
        public void onViewDetachedFromWindow(View view) {
            clearFirstTap(false);
            GESTURES.remove(view);
            view.removeOnAttachStateChangeListener(this);
        }
    }
}
