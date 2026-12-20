package com.example.flymestatusbarsizer.feature.ime;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.SettingsStore;

import android.Manifest;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Region;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.InputMethod;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

public final class ImeHooks {
    private static final int TOOLBAR_HEIGHT_DP = 40;
    private static final int TEXT_ROW_HEIGHT_DP = 20;
    private static final int COMPACT_TOOLBAR_HEIGHT_DP = 32;
    private static final int COMPACT_TEXT_ROW_HEIGHT_DP = 16;
    private static final int COMPACT_MIN_WIDTH_DP = 220;
    private static final int COMPACT_MAX_WIDTH_DP = 360;
    private static final int COMPACT_DEFAULT_WIDTH_DP = 340;
    private static final int COMPACT_EDGE_MARGIN_DP = 8;
    private static final int COMPACT_KEYBOARD_GAP_DP = 4;
    private static final int TOUCHABLE_INSETS_REGION = 3;

    private static final WeakHashMap<Object, View> TRACKED_INPUT_METHOD_VIEWS = new WeakHashMap<>();
    private static final WeakHashMap<Object, OverlayState> OVERLAY_STATES = new WeakHashMap<>();
    private static final WeakHashMap<Object, Object> NAV_CONTROLLER_TO_SERVICE = new WeakHashMap<>();
    private static final WeakHashMap<Object, FloatingSnapshot> FLOATING_STATES = new WeakHashMap<>();

    private enum EffectiveMode {
        NORMAL,
        COMPACT_BOTTOM,
        FOLLOW_FLOATING,
        HIDDEN
    }

    private ImeHooks() {
    }

    public static boolean isInputMethodProcess(String packageName, String processName) {
        if (processName == null) return false;
        try {
            Object manager = Class.forName("android.app.AppGlobals")
                    .getMethod("getPackageManager").invoke(null);
            if (manager == null) return false;
            Class<?> type = Class.forName("android.content.pm.IPackageManager");
            int userId = (Integer) UserHandle.class.getMethod("myUserId").invoke(null);
            Intent intent = new Intent(InputMethod.SERVICE_INTERFACE).setPackage(packageName);
            int flags = PackageManager.MATCH_DIRECT_BOOT_AWARE | PackageManager.MATCH_DIRECT_BOOT_UNAWARE;
            Object result;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result = type.getMethod("queryIntentServices", Intent.class, String.class, long.class, int.class)
                        .invoke(manager, intent, null, (long) flags, userId);
            } else {
                result = type.getMethod("queryIntentServices", Intent.class, String.class, int.class, int.class)
                        .invoke(manager, intent, null, flags, userId);
            }
            if (result == null) return false;
            List<?> services = (List<?>) result.getClass().getMethod("getList").invoke(result);
            for (Object item : services) {
                if (item instanceof ResolveInfo info && info.serviceInfo != null
                        && Manifest.permission.BIND_INPUT_METHOD.equals(info.serviceInfo.permission)
                        && processName.equals(info.serviceInfo.processName)) {
                    return true;
                }
            }
            return false;
        } catch (ReflectiveOperationException error) {
            return false;
        }
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        hookInputMethodService(module, loader);
    }

    public static void refreshTrackedInputMethodViews() {
        Runnable refresh = () -> {
            ArrayList<Object> services = new ArrayList<>(TRACKED_INPUT_METHOD_VIEWS.keySet());
            for (Object service : services) {
                View inputView = TRACKED_INPUT_METHOD_VIEWS.get(service);
                if (service != null && inputView != null) {
                    refreshImeToolbar(service, inputView);
                }
            }
        };
        if (FlymeStatusBarSizer.getMainHandler() != null) {
            FlymeStatusBarSizer.postToMainHandler(refresh);
        } else {
            refresh.run();
        }
    }

    private static void hookInputMethodService(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "android.inputmethodservice.InputMethodService", false, loader);
            Method setInputView = clazz.getDeclaredMethod("setInputView", View.class);
            setInputView.setAccessible(true);
            module.intercept(setInputView, chain -> {
                Object result = chain.proceed();
                Object service = chain.getThisObject();
                Object argument = chain.getArg(0);
                if (service instanceof Context && argument instanceof View) {
                    Context context = (Context) service;
                    View inputView = (View) argument;
                    FlymeStatusBarSizer.rememberSystemUiContext(context);
                    FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
                    registerNavController(service);
                    TRACKED_INPUT_METHOD_VIEWS.put(service, inputView);
                    postRefresh(service, inputView);
                }
                return result;
            });

            Class<?> editorInfoClass = Class.forName(
                    "android.view.inputmethod.EditorInfo", false, loader);
            Method onStartInputView = clazz.getDeclaredMethod(
                    "onStartInputView", editorInfoClass, boolean.class);
            onStartInputView.setAccessible(true);
            module.intercept(onStartInputView, chain -> {
                Object result = chain.proceed();
                Object service = chain.getThisObject();
                registerNavController(service);
                postTrackedRefresh(service);
                return result;
            });

            Method updateInputViewShown = clazz.getDeclaredMethod("updateInputViewShown");
            updateInputViewShown.setAccessible(true);
            module.intercept(updateInputViewShown, chain -> {
                Object result = chain.proceed();
                Object service = chain.getThisObject();
                registerNavController(service);
                postTrackedRefresh(service);
                return result;
            });

            try {
                Method onConfigurationChanged = clazz.getDeclaredMethod(
                        "onConfigurationChanged", Configuration.class);
                onConfigurationChanged.setAccessible(true);
                module.intercept(onConfigurationChanged, chain -> {
                    Object result = chain.proceed();
                    Object service = chain.getThisObject();
                    FLOATING_STATES.remove(service);
                    postTrackedRefresh(service);
                    return result;
                });
            } catch (Throwable error) {
                FlymeStatusBarSizer.logImeWarning(
                        "Failed to hook InputMethodService.onConfigurationChanged", error);
            }

            hookNavigationBarControllerInsets(module, loader);
        } catch (Throwable error) {
            FlymeStatusBarSizer.logImeWarning("Failed to hook InputMethodService", error);
        }
    }

    private static void hookNavigationBarControllerInsets(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> navControllerClass = Class.forName(
                    "android.inputmethodservice.NavigationBarController", false, loader);
            Class<?> imsInsetsClass = Class.forName(
                    "android.inputmethodservice.InputMethodService$Insets", false, loader);
            Class<?> internalInsetsClass = Class.forName(
                    "android.view.ViewTreeObserver$InternalInsetsInfo", false, loader);
            Method updateTouchableInsets = navControllerClass.getDeclaredMethod(
                    "updateTouchableInsets", imsInsetsClass, internalInsetsClass);
            updateTouchableInsets.setAccessible(true);
            module.intercept(updateTouchableInsets, chain -> {
                Object result = chain.proceed();
                try {
                    onTouchableInsetsUpdated(
                            chain.getThisObject(), chain.getArg(0), chain.getArg(1));
                } catch (Throwable error) {
                    FlymeStatusBarSizer.logImeWarning(
                            "Failed to update IME toolbar from touchable insets", error);
                }
                return result;
            });
        } catch (Throwable error) {
            FlymeStatusBarSizer.logImeWarning(
                    "Failed to hook NavigationBarController.updateTouchableInsets", error);
        }
    }

    private static void registerNavController(Object service) {
        if (service == null) {
            return;
        }
        Object navController = FlymeStatusBarSizer.getFieldCompat(service, "mNavigationBarController");
        if (navController != null) {
            NAV_CONTROLLER_TO_SERVICE.put(navController, service);
        }
    }

    private static Object resolveServiceForNavController(Object navController) {
        if (navController == null) {
            return null;
        }
        Object service = NAV_CONTROLLER_TO_SERVICE.get(navController);
        if (service != null) {
            return service;
        }
        Object impl = FlymeStatusBarSizer.getFieldCompat(navController, "mImpl");
        if (impl != null) {
            service = FlymeStatusBarSizer.getFieldCompat(impl, "mService");
            if (service != null) {
                NAV_CONTROLLER_TO_SERVICE.put(navController, service);
            }
        }
        return service;
    }

    private static void onTouchableInsetsUpdated(
            Object navController, Object originalInsets, Object internalInsetsInfo) {
        if (originalInsets == null || internalInsetsInfo == null) {
            return;
        }
        Object service = resolveServiceForNavController(navController);
        if (service == null) {
            return;
        }
        View inputView = TRACKED_INPUT_METHOD_VIEWS.get(service);
        ViewGroup inputFrame = asViewGroup(
                FlymeStatusBarSizer.getFieldCompat(service, "mInputFrame"));
        if (inputView == null || inputFrame == null || inputFrame.getVisibility() != View.VISIBLE) {
            return;
        }
        Context context = inputView.getContext();
        if (context == null) {
            return;
        }
        View windowRoot = resolveWindowDecorView(service, inputFrame);
        int windowWidth = windowRoot != null ? windowRoot.getWidth() : 0;
        int windowHeight = windowRoot != null ? windowRoot.getHeight() : 0;
        if (windowWidth <= 0 || windowHeight <= 0) {
            DisplayMetrics dm = context.getResources().getDisplayMetrics();
            windowWidth = dm.widthPixels;
            windowHeight = dm.heightPixels;
        }
        if (windowWidth <= 0 || windowHeight <= 0) {
            return;
        }

        boolean landscape = isLandscape(context, windowWidth, windowHeight);
        int touchableInsets = safeIntField(originalInsets, "touchableInsets", -1);
        int contentTopInsets = safeIntField(originalInsets, "contentTopInsets", -1);
        Object regionObj = FlymeStatusBarSizer.getFieldCompat(originalInsets, "touchableRegion");
        Region originalRegion = regionObj instanceof Region ? (Region) regionObj : null;

        boolean floating = false;
        Rect floatingBounds = null;
        if (touchableInsets == TOUCHABLE_INSETS_REGION
                && originalRegion != null && !originalRegion.isEmpty()) {
            Rect bounds = originalRegion.getBounds();
            int minKeyboardWidth = FlymeStatusBarSizer.dp(context, 100);
            int minKeyboardHeight = FlymeStatusBarSizer.dp(context, 80);
            boolean validSize = bounds.width() >= minKeyboardWidth
                    && bounds.height() >= minKeyboardHeight;
            boolean narrowerThanWindow = bounds.width() < Math.round(windowWidth * 0.85f);
            boolean doesNotPushContent = contentTopInsets >= windowHeight
                    - FlymeStatusBarSizer.dp(context, 64);
            boolean liftedFromBottom = (windowHeight - bounds.bottom)
                    > FlymeStatusBarSizer.dp(context, 48);
            if (validSize && narrowerThanWindow
                    && (landscape || doesNotPushContent || liftedFromBottom)) {
                floating = true;
                floatingBounds = new Rect(bounds);
            }
        }

        FloatingSnapshot previous = FLOATING_STATES.get(service);
        FloatingSnapshot currentSnapshot = new FloatingSnapshot(
                floating, landscape, floatingBounds, windowWidth, windowHeight);
        FLOATING_STATES.put(service, currentSnapshot);

        boolean stateTransitioned = previous == null
                || previous.isFloating != floating
                || previous.isLandscape != landscape;

        OverlayState overlay = OVERLAY_STATES.get(service);
        boolean needsRefresh = stateTransitioned;

        if (overlay != null && overlay.toolbar.getParent() == inputFrame
                && overlay.toolbar.getVisibility() == View.VISIBLE) {
            if (overlay.isFloating != floating || overlay.isLandscape != landscape) {
                needsRefresh = true;
            }
            if (overlay.effectiveMode == EffectiveMode.FOLLOW_FLOATING
                    && floating && floatingBounds != null) {
                int frameWidth = resolveFrameWidth(inputFrame, windowWidth);
                int frameHeight = resolveFrameHeight(inputFrame, windowHeight);
                int targetWidth = computeCompactWidth(context, frameWidth, floatingBounds);
                if (Math.abs(targetWidth - overlay.barWidth) > FlymeStatusBarSizer.dp(context, 4)) {
                    needsRefresh = true;
                }
                int[] frameLoc = new int[2];
                inputFrame.getLocationInWindow(frameLoc);
                int[] pos = computeFollowPosition(
                        context, floatingBounds, frameLoc, frameWidth, frameHeight,
                        overlay.barWidth, overlay.barHeight);
                if (overlay.toolbar.getTranslationX() != pos[0]) {
                    overlay.toolbar.setTranslationX(pos[0]);
                }
                if (overlay.toolbar.getTranslationY() != pos[1]) {
                    overlay.toolbar.setTranslationY(pos[1]);
                }
                if (touchableInsets == TOUCHABLE_INSETS_REGION) {
                    Rect toolbarWindowRect = new Rect(
                            frameLoc[0] + pos[0],
                            frameLoc[1] + pos[1],
                            frameLoc[0] + pos[0] + overlay.barWidth,
                            frameLoc[1] + pos[1] + overlay.barHeight);
                    unionTouchableRect(internalInsetsInfo, toolbarWindowRect);
                }
            } else if (touchableInsets == TOUCHABLE_INSETS_REGION) {
                Rect toolbarWindowRect = resolveToolbarWindowRect(
                        overlay, inputFrame, windowWidth, windowHeight);
                if (toolbarWindowRect != null) {
                    unionTouchableRect(internalInsetsInfo, toolbarWindowRect);
                }
            }
        }

        if (needsRefresh) {
            postRefresh(service, inputView);
        }
    }

    private static void postTrackedRefresh(Object service) {
        View inputView = TRACKED_INPUT_METHOD_VIEWS.get(service);
        if (inputView != null) {
            postRefresh(service, inputView);
        }
    }

    private static void postRefresh(Object service, View inputView) {
        Runnable refresh = () -> refreshImeToolbar(service, inputView);
        if (!inputView.post(refresh) && FlymeStatusBarSizer.getMainHandler() != null) {
            FlymeStatusBarSizer.postToMainHandler(refresh);
        }
    }

    private static void refreshImeToolbar(Object service, View inputView) {
        Context context = inputView.getContext();
        FlymeStatusBarSizer.ImeConfigSnapshot config =
                FlymeStatusBarSizer.loadImeConfig(context);
        if (config == null || !config.enabled || !config.imeToolbarEnabled) {
            detachOverlay(service);
            return;
        }
        ViewGroup inputFrame = asViewGroup(
                FlymeStatusBarSizer.getFieldCompat(service, "mInputFrame"));
        if (inputFrame == null) {
            return;
        }

        View windowRoot = resolveWindowDecorView(service, inputFrame);
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int windowWidth = windowRoot != null && windowRoot.getWidth() > 0
                ? windowRoot.getWidth() : dm.widthPixels;
        int windowHeight = windowRoot != null && windowRoot.getHeight() > 0
                ? windowRoot.getHeight() : dm.heightPixels;
        int frameWidth = resolveFrameWidth(inputFrame, windowWidth);
        int frameHeight = resolveFrameHeight(inputFrame, windowHeight);

        FloatingSnapshot snapshot = FLOATING_STATES.get(service);
        boolean landscape = isLandscape(context, windowWidth, windowHeight);
        boolean floating = snapshot != null && snapshot.isFloating
                && snapshot.isLandscape == landscape && snapshot.floatingBounds != null;
        Rect floatingBounds = floating ? snapshot.floatingBounds : null;

        EffectiveMode effectiveMode = resolveEffectiveMode(
                config.imeControlBarLandscapeFloatingMode, landscape, floating);
        if (effectiveMode == EffectiveMode.HIDDEN) {
            detachOverlay(service);
            return;
        }

        boolean compact = effectiveMode == EffectiveMode.COMPACT_BOTTOM
                || effectiveMode == EffectiveMode.FOLLOW_FLOATING;
        int baseHeightDp = compact ? COMPACT_TOOLBAR_HEIGHT_DP : TOOLBAR_HEIGHT_DP;
        int textRowHeightDp = compact ? COMPACT_TEXT_ROW_HEIGHT_DP : TEXT_ROW_HEIGHT_DP;
        int totalHeightDp = baseHeightDp
                + (config.imeControlBarExpansionEnabled ? textRowHeightDp : 0);
        int barHeight = FlymeStatusBarSizer.dp(context, totalHeightDp);
        int barWidth = compact
                ? computeCompactWidth(
                        context,
                        frameWidth,
                        effectiveMode == EffectiveMode.FOLLOW_FLOATING ? floatingBounds : null)
                : ViewGroup.LayoutParams.MATCH_PARENT;
        int iconColor = ImeToolbarIcons.resolveIconColor(context);

        OverlayState current = OVERLAY_STATES.get(service);
        if (current != null && current.inputView == inputView
                && current.toolbar.getParent() == inputFrame
                && current.matches(config, iconColor, effectiveMode, barWidth, barHeight,
                        landscape, floating)) {
            if (effectiveMode == EffectiveMode.FOLLOW_FLOATING && floatingBounds != null) {
                int[] frameLoc = new int[2];
                inputFrame.getLocationInWindow(frameLoc);
                int[] pos = computeFollowPosition(
                        context, floatingBounds, frameLoc, frameWidth, frameHeight,
                        barWidth, barHeight);
                current.toolbar.setTranslationX(pos[0]);
                current.toolbar.setTranslationY(pos[1]);
            }
            ImeToolbarActions.refreshActionButtonStates(service, current.toolbar,
                    config.imeControlBarIconAlphaPercent);
            return;
        }

        detachOverlay(service);
        LinearLayout toolbar = createToolbar(context, service, config, compact, iconColor);
        FrameLayout.LayoutParams toolbarParams;
        if (effectiveMode == EffectiveMode.FOLLOW_FLOATING && floatingBounds != null) {
            toolbarParams = new FrameLayout.LayoutParams(
                    barWidth, barHeight, Gravity.TOP | Gravity.START);
            int[] frameLoc = new int[2];
            inputFrame.getLocationInWindow(frameLoc);
            int[] pos = computeFollowPosition(
                    context, floatingBounds, frameLoc, frameWidth, frameHeight,
                    barWidth, barHeight);
            toolbar.setTranslationX(pos[0]);
            toolbar.setTranslationY(pos[1]);
        } else if (effectiveMode == EffectiveMode.COMPACT_BOTTOM) {
            toolbarParams = new FrameLayout.LayoutParams(
                    barWidth, barHeight, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            int yOffsetPx = Math.round((config.imeControlBarYOffsetTenthDp / 10f) * dm.density);
            int extraBottom = floating ? FlymeStatusBarSizer.dp(context, COMPACT_KEYBOARD_GAP_DP) : 0;
            toolbarParams.bottomMargin = floating
                    ? Math.max(extraBottom, yOffsetPx + extraBottom)
                    : yOffsetPx;
            toolbar.setTranslationX(0f);
            toolbar.setTranslationY(0f);
        } else {
            toolbarParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, barHeight, Gravity.BOTTOM);
            toolbarParams.bottomMargin = Math.round(
                    (config.imeControlBarYOffsetTenthDp / 10f) * dm.density);
            toolbar.setTranslationX(0f);
            toolbar.setTranslationY(0f);
        }

        inputFrame.addView(toolbar, toolbarParams);
        OVERLAY_STATES.put(service, new OverlayState(
                inputView, toolbar, config, iconColor, effectiveMode,
                barWidth, barHeight, landscape, floating));
        inputFrame.requestLayout();
        inputFrame.invalidate();
    }

    private static EffectiveMode resolveEffectiveMode(
            int strategy, boolean landscape, boolean floating) {
        if (!landscape && !floating) {
            return EffectiveMode.NORMAL;
        }
        switch (SettingsStore.normalizeImeControlBarLandscapeFloatingMode(strategy)) {
            case SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_FOLLOW:
                return floating ? EffectiveMode.FOLLOW_FLOATING : EffectiveMode.COMPACT_BOTTOM;
            case SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_COMPACT:
                return EffectiveMode.COMPACT_BOTTOM;
            case SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_HIDE:
                return EffectiveMode.HIDDEN;
            case SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_DEFAULT:
            default:
                return EffectiveMode.NORMAL;
        }
    }

    private static int computeCompactWidth(Context context, int frameWidth, Rect floatingBounds) {
        int horizontalMargin = FlymeStatusBarSizer.dp(
                context, floatingBounds != null ? COMPACT_EDGE_MARGIN_DP * 2 : 24);
        int maxAllowed = Math.max(
                FlymeStatusBarSizer.dp(context, 160),
                frameWidth - horizontalMargin);
        if (floatingBounds != null && floatingBounds.width() > 0) {
            int minAllowed = Math.min(maxAllowed, FlymeStatusBarSizer.dp(context, COMPACT_MIN_WIDTH_DP));
            int cap = Math.min(maxAllowed, FlymeStatusBarSizer.dp(context, COMPACT_MAX_WIDTH_DP));
            return Math.max(minAllowed, Math.min(cap, floatingBounds.width()));
        }
        return Math.min(maxAllowed, FlymeStatusBarSizer.dp(context, COMPACT_DEFAULT_WIDTH_DP));
    }

    private static int[] computeFollowPosition(
            Context context, Rect floatingBounds, int[] frameLoc,
            int frameWidth, int frameHeight, int barWidth, int barHeight) {
        int edgeX = FlymeStatusBarSizer.dp(context, COMPACT_EDGE_MARGIN_DP);
        int edgeY = FlymeStatusBarSizer.dp(context, COMPACT_KEYBOARD_GAP_DP);
        int gap = FlymeStatusBarSizer.dp(context, COMPACT_KEYBOARD_GAP_DP);

        int localCenterX = floatingBounds.centerX() - frameLoc[0];
        int localTop = floatingBounds.top - frameLoc[1];
        int localBottom = floatingBounds.bottom - frameLoc[1];

        int maxX = Math.max(edgeX, frameWidth - barWidth - edgeX);
        int barX = Math.max(edgeX, Math.min(maxX, localCenterX - barWidth / 2));

        int belowY = localBottom + gap;
        int aboveY = localTop - gap - barHeight;
        int maxY = Math.max(edgeY, frameHeight - barHeight - edgeY);
        int barY;
        if (belowY + barHeight <= frameHeight - edgeY) {
            barY = Math.max(edgeY, belowY);
        } else if (aboveY >= edgeY) {
            barY = Math.min(maxY, aboveY);
        } else {
            barY = Math.max(edgeY, Math.min(maxY, belowY));
        }
        return new int[]{barX, barY};
    }

    private static Rect resolveToolbarWindowRect(
            OverlayState overlay, ViewGroup inputFrame, int windowWidth, int windowHeight) {
        LinearLayout toolbar = overlay.toolbar;
        int width = toolbar.getWidth();
        int height = toolbar.getHeight();
        if (width > 0 && height > 0) {
            int[] loc = new int[2];
            toolbar.getLocationInWindow(loc);
            return new Rect(loc[0], loc[1], loc[0] + width, loc[1] + height);
        }
        int frameWidth = resolveFrameWidth(inputFrame, windowWidth);
        int frameHeight = resolveFrameHeight(inputFrame, windowHeight);
        int[] frameLoc = new int[2];
        inputFrame.getLocationInWindow(frameLoc);
        int resolvedWidth = overlay.barWidth > 0 ? overlay.barWidth : frameWidth;
        int resolvedHeight = overlay.barHeight > 0 ? overlay.barHeight : 0;
        if (resolvedWidth <= 0 || resolvedHeight <= 0) {
            return null;
        }
        int left = frameLoc[0] + Math.max(0, (frameWidth - resolvedWidth) / 2);
        int bottomMargin = 0;
        ViewGroup.LayoutParams lp = toolbar.getLayoutParams();
        if (lp instanceof FrameLayout.LayoutParams) {
            bottomMargin = ((FrameLayout.LayoutParams) lp).bottomMargin;
        }
        int bottom = frameLoc[1] + frameHeight - bottomMargin;
        return new Rect(left, bottom - resolvedHeight, left + resolvedWidth, bottom);
    }

    private static void unionTouchableRect(Object internalInsetsInfo, Rect rect) {
        if (internalInsetsInfo == null || rect == null || rect.isEmpty()) {
            return;
        }
        Object regionObj = FlymeStatusBarSizer.getFieldCompat(internalInsetsInfo, "touchableRegion");
        if (regionObj instanceof Region) {
            ((Region) regionObj).union(rect);
        }
    }

    private static View resolveWindowDecorView(Object service, View fallbackView) {
        Object windowObj = FlymeStatusBarSizer.getFieldCompat(service, "mWindow");
        if (windowObj instanceof Dialog) {
            Window window = ((Dialog) windowObj).getWindow();
            if (window != null) {
                View decor = window.peekDecorView();
                if (decor != null) {
                    return decor;
                }
            }
        }
        return fallbackView != null ? fallbackView.getRootView() : null;
    }

    private static int resolveFrameWidth(ViewGroup inputFrame, int fallbackWidth) {
        int width = inputFrame != null ? inputFrame.getWidth() : 0;
        return width > 0 ? width : fallbackWidth;
    }

    private static int resolveFrameHeight(ViewGroup inputFrame, int fallbackHeight) {
        int height = inputFrame != null ? inputFrame.getHeight() : 0;
        return height > 0 ? height : fallbackHeight;
    }

    private static boolean isLandscape(Context context, int windowWidth, int windowHeight) {
        if (context != null) {
            int orientation = context.getResources().getConfiguration().orientation;
            if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
                return true;
            }
            if (orientation == Configuration.ORIENTATION_PORTRAIT) {
                return false;
            }
        }
        return windowWidth > windowHeight;
    }

    private static int safeIntField(Object target, String name, int fallback) {
        Object value = FlymeStatusBarSizer.getFieldCompat(target, name);
        return value instanceof Integer ? (Integer) value : fallback;
    }

    private static LinearLayout createToolbar(
            Context context, Object service, FlymeStatusBarSizer.ImeConfigSnapshot config,
            boolean compact, int iconColor) {
        LinearLayout toolbar = new LinearLayout(context);
        toolbar.setOrientation(LinearLayout.VERTICAL);
        if (compact) {
            toolbar.setBackground(createCompactBackground(context, iconColor));
            toolbar.setElevation(FlymeStatusBarSizer.dp(context, 2));
        }
        int rowHeightDp = compact ? COMPACT_TOOLBAR_HEIGHT_DP : TOOLBAR_HEIGHT_DP;
        int textHeightDp = compact ? COMPACT_TEXT_ROW_HEIGHT_DP : TEXT_ROW_HEIGHT_DP;
        if (config.imeControlBarExpansionEnabled) {
            LinearLayout textRow = createToolbarRow(context, service, config,
                    ImeToolbarSpec.resolveTextSlots(config.imeControlBarTextSlots), true, compact);
            toolbar.addView(textRow, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    FlymeStatusBarSizer.dp(context, textHeightDp)));
        }
        LinearLayout buttonRow = createToolbarRow(context, service, config,
                ImeToolbarSpec.resolveButtonSlots(config), false, compact);
        toolbar.addView(buttonRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                FlymeStatusBarSizer.dp(context, rowHeightDp)));
        ImeToolbarActions.refreshActionButtonStates(service, toolbar,
                config.imeControlBarIconAlphaPercent);
        return toolbar;
    }

    private static GradientDrawable createCompactBackground(Context context, int iconColor) {
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(FlymeStatusBarSizer.dp(context, 16));
        boolean darkSurface = iconColor == Color.WHITE;
        background.setColor(darkSurface ? 0xC41E1F24 : 0xD6F4F5F8);
        background.setStroke(
                Math.max(1, Math.round(context.getResources().getDisplayMetrics().density * 0.5f)),
                darkSurface ? 0x28FFFFFF : 0x1F000000);
        return background;
    }

    private static LinearLayout createToolbarRow(Context context, Object service,
            FlymeStatusBarSizer.ImeConfigSnapshot config, ArrayList<String> slots,
            boolean textOnly, boolean compact) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int horizontalPad = FlymeStatusBarSizer.dp(context, compact ? 6 : 4);
        int verticalPad = textOnly ? 0 : FlymeStatusBarSizer.dp(context, 2);
        row.setPadding(horizontalPad, verticalPad, horizontalPad, verticalPad);
        float basePaddingDp = compact ? 6f : 8f;
        for (int slotIndex = 0; slotIndex < slots.size(); slotIndex++) {
            String action = slots.get(slotIndex);
            if (TextUtils.isEmpty(action)
                    || (textOnly && !ImeToolbarSpec.isTextContentAction(action))) {
                View spacer = new View(context);
                row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                continue;
            }
            int span = ImeToolbarSpec.getButtonSpan(action);
            ImageButton iconButton = new ImageButton(context);
            iconButton.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iconButton.setImageDrawable(ImeToolbarSpec.isBackButton(action)
                    ? ImeToolbarIcons.createKeyboardDismissDrawable(context)
                    : ImeToolbarIcons.createIconDrawable(context, action));
            iconButton.setContentDescription(ImeToolbarSpec.getButtonLabel(action));
            iconButton.setBackgroundColor(0);
            View button = iconButton;
            button.setTag(action);
            int alpha = Math.max(10, Math.min(100, config.imeControlBarIconAlphaPercent));
            if (button instanceof ImageButton) {
                ((ImageButton) button).setImageAlpha(255);
            }
            float buttonAlpha = alpha / 100f;
            button.setAlpha(buttonAlpha);
            int scale = Math.max(60, Math.min(180, config.imeControlBarIconScalePercent));
            int padding = textOnly ? 0 : Math.max(0, Math.round((basePaddingDp * 100f / scale)
                    * context.getResources().getDisplayMetrics().density));
            button.setPadding(padding, padding, padding, padding);
            row.addView(button, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT,
                    span));
            if (ImeToolbarSpec.isBackButton(action)) {
                button.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    hideKeyboard(service);
                });
            } else {
                ImeToolbarActions.bindActionButtonView(service, button);
            }
            slotIndex += span - 1;
        }
        return row;
    }

    private static void detachOverlay(Object service) {
        OverlayState state = OVERLAY_STATES.remove(service);
        if (state == null) {
            return;
        }
        ViewGroup parent = asViewGroup(state.toolbar.getParent());
        if (parent != null) {
            parent.removeView(state.toolbar);
            parent.requestLayout();
            parent.invalidate();
        }
    }

    private static void hideKeyboard(Object service) {
        if (service instanceof InputMethodService) {
            ((InputMethodService) service).requestHideSelf(0);
        } else {
            FlymeStatusBarSizer.invokeMethodCompat(
                    service, "requestHideSelf", new Class[]{int.class}, 0);
        }
    }

    private static ViewGroup asViewGroup(Object value) {
        return value instanceof ViewGroup ? (ViewGroup) value : null;
    }

    private static final class FloatingSnapshot {
        final boolean isFloating;
        final boolean isLandscape;
        final Rect floatingBounds;
        final int windowWidth;
        final int windowHeight;

        FloatingSnapshot(boolean isFloating, boolean isLandscape,
                Rect floatingBounds, int windowWidth, int windowHeight) {
            this.isFloating = isFloating;
            this.isLandscape = isLandscape;
            this.floatingBounds = floatingBounds;
            this.windowWidth = windowWidth;
            this.windowHeight = windowHeight;
        }
    }

    private static final class OverlayState {
        final View inputView;
        final LinearLayout toolbar;
        final String buttonSlots;
        final boolean expansionEnabled;
        final String textSlots;
        final int iconScale;
        final int iconAlpha;
        final int yOffset;
        final int iconColor;
        final int landscapeFloatingMode;
        final EffectiveMode effectiveMode;
        final int barWidth;
        final int barHeight;
        final boolean isLandscape;
        final boolean isFloating;

        OverlayState(View inputView, LinearLayout toolbar,
                FlymeStatusBarSizer.ImeConfigSnapshot config, int iconColor,
                EffectiveMode effectiveMode, int barWidth, int barHeight,
                boolean isLandscape, boolean isFloating) {
            this.inputView = inputView;
            this.toolbar = toolbar;
            this.buttonSlots = config.imeControlBarButtonSlots;
            this.expansionEnabled = config.imeControlBarExpansionEnabled;
            this.textSlots = config.imeControlBarTextSlots;
            this.iconScale = config.imeControlBarIconScalePercent;
            this.iconAlpha = config.imeControlBarIconAlphaPercent;
            this.yOffset = config.imeControlBarYOffsetTenthDp;
            this.iconColor = iconColor;
            this.landscapeFloatingMode = config.imeControlBarLandscapeFloatingMode;
            this.effectiveMode = effectiveMode;
            this.barWidth = barWidth;
            this.barHeight = barHeight;
            this.isLandscape = isLandscape;
            this.isFloating = isFloating;
        }

        boolean matches(FlymeStatusBarSizer.ImeConfigSnapshot config, int currentIconColor,
                EffectiveMode mode, int width, int height,
                boolean landscape, boolean floating) {
            return iconScale == config.imeControlBarIconScalePercent
                    && iconAlpha == config.imeControlBarIconAlphaPercent
                    && yOffset == config.imeControlBarYOffsetTenthDp
                    && expansionEnabled == config.imeControlBarExpansionEnabled
                    && iconColor == currentIconColor
                    && landscapeFloatingMode == config.imeControlBarLandscapeFloatingMode
                    && effectiveMode == mode
                    && barWidth == width
                    && barHeight == height
                    && isLandscape == landscape
                    && isFloating == floating
                    && java.util.Objects.equals(buttonSlots, config.imeControlBarButtonSlots)
                    && java.util.Objects.equals(textSlots, config.imeControlBarTextSlots);
        }
    }
}
