package com.example.flymestatusbarsizer.feature.statusbar;

import android.util.Log;
import android.view.ViewGroup;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Set;
import java.util.function.Consumer;

/** Uses the container's own measurement and visibility logic for every kind of system icon. */
public final class StatusBarIconVisibilityHooks {
    private static final String TAG = "StatusBarIconVisibility";
    private StatusBarIconVisibilityHooks() {}

    public static void install(FlymeStatusBarSizer module, ClassLoader loader, Set<String> hiddenSlots,
            Consumer<ViewGroup> updateTranslations) {
        if (hiddenSlots.isEmpty() && updateTranslations == null) return;
        try {
            Class<?> type = Class.forName(
                    "com.android.systemui.statusbar.phone.StatusIconContainer", false, loader);
            Method translate = type.getDeclaredMethod("calculateIconTranslations");
            Binding binding = hiddenSlots.isEmpty() ? null : new Binding(type);
            if (binding != null) {
                Method measure = type.getDeclaredMethod("onMeasure", int.class, int.class);
                module.intercept(measure, chain ->
                        binding.withHiddenSlots(chain.getThisObject(), hiddenSlots, chain::proceed));
            }
            module.intercept(translate, chain -> {
                ViewGroup container = (ViewGroup) chain.getThisObject();
                Object result = binding == null ? chain.proceed()
                        : binding.withHiddenSlots(container, hiddenSlots, chain::proceed);
                if (updateTranslations != null) updateTranslations.accept(container);
                return result;
            });
        } catch (Throwable error) {
            Log.w(TAG, "Status icon layout hooks unavailable", error);
        }
    }

    @FunctionalInterface
    interface LayoutPass {
        Object run() throws Throwable;
    }

    static final class Binding {
        private final Field ignoredSlots;

        Binding(Class<?> type) throws ReflectiveOperationException {
            ignoredSlots = type.getDeclaredField("mIgnoredSlots");
            ignoredSlots.setAccessible(true);
        }

        Object withHiddenSlots(Object container, Set<String> hiddenSlots, LayoutPass layout) throws Throwable {
            Object original = ignoredSlots.get(container);
            if (!(original instanceof ArrayList<?> nativeSlots)) return layout.run();
            if (nativeSlots.containsAll(hiddenSlots)) return layout.run();
            ArrayList<Object> effective = new ArrayList<>(nativeSlots);
            for (String slot : hiddenSlots) {
                if (!effective.contains(slot)) effective.add(slot);
            }
            // Both hooked methods only read this list. Overlay it for the synchronous layout pass;
            // native add/remove calls outside the pass retain their own reasons for hiding icons.
            ignoredSlots.set(container, effective);
            try {
                return layout.run();
            } finally {
                ignoredSlots.set(container, original);
            }
        }
    }
}
