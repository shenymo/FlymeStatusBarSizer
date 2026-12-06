package com.example.flymestatusbarsizer.feature.mback;

import static com.example.flymestatusbarsizer.status.HookStatusReporter.installIf;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.feature.onehanded.OneStepFlowLog;
import com.example.flymestatusbarsizer.feature.clock.ClockDetailPopupBridge;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import java.lang.ref.WeakReference;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class MBackHooks {
    private static final int MBACK_LONG_TOUCH_ACTION_INTENT_URI = 0;
    private static final int MBACK_LONG_TOUCH_ACTION_CLOCK_POPUP = 1;
    private static final int MBACK_LONG_TOUCH_ACTION_STAR_APPS = 2;
    private static WeakReference<View> latestMBackButtonRef = new WeakReference<>(null);

    private MBackHooks() {
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader, ModuleConfig config) {
        if (module == null || loader == null) {
            return;
        }
        installIf("mbackLongTouch", config, c -> c.mbackLongTouchIntentEnabled, () -> {
            hookLongTouchIntent(module, loader);
            hookMBackControllerTouch(module, loader);
            hookMBackMotionEvents(module, loader);
            hookNavBarPressureEvents(module, loader);
        });
        installIf("mbackTouchArea", config, c -> c.mbackNavigationEnabled && c.mbackPillInteractionSyncEnabled,
                () -> hookMBackTouchArea(module, loader));
        installIf("mbackTransparency", config, c -> c.mbackNavigationEnabled && c.mbackNavBarTransparent,
                () -> hookNavBarTransparency(module, loader));
        installIf("mbackNavigation", config, c -> c.mbackNavigationEnabled, () -> {
            hookInsetOverride(module, loader);
            hookNavBarHeight(module, loader);
        });
        installIf("mbackButton", config, c -> c.mbackNavigationEnabled || c.mbackLongTouchIntentEnabled,
                () -> hookMBackButton(module, loader, config.mbackNavigationEnabled));
    }

    public static String resolveLongTouchIntentUri(Context context, String fromWhere) {
        FlymeStatusBarSizer.MBackConfigSnapshot config = FlymeStatusBarSizer.loadMBackConfig(context);
        if (!config.mbackLongTouchIntentEnabled
                || config.mbackLongTouchAction != MBACK_LONG_TOUCH_ACTION_INTENT_URI
                || !"press_navigation".equals(fromWhere)) {
            return null;
        }
        String intentUri = config.mbackLongTouchIntentUri;
        if (intentUri == null) {
            return null;
        }
        String trimmed = intentUri.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static boolean shouldShowClockPopup(Context context, String fromWhere) {
        FlymeStatusBarSizer.MBackConfigSnapshot config = FlymeStatusBarSizer.loadMBackConfig(context);
        return config.mbackLongTouchIntentEnabled
                && config.mbackLongTouchAction == MBACK_LONG_TOUCH_ACTION_CLOCK_POPUP
                && "press_navigation".equals(fromWhere);
    }

    public static boolean shouldShowStarApps(Context context, String fromWhere) {
        FlymeStatusBarSizer.MBackConfigSnapshot config = FlymeStatusBarSizer.loadMBackConfig(context);
        return config.mbackLongTouchIntentEnabled
                && config.mbackLongTouchAction == MBACK_LONG_TOUCH_ACTION_STAR_APPS
                && "press_navigation".equals(fromWhere);
    }

    public static void rememberMBackButton(View view) {
        if (view == null) {
            return;
        }
        latestMBackButtonRef = new WeakReference<>(view);
    }

    public static View resolveMBackButtonAnchor() {
        View view = latestMBackButtonRef.get();
        return view != null && view.isAttachedToWindow() ? view : null;
    }

    public static void refreshTrackedView() {
        View view = resolveMBackButtonAnchor();
        if (view != null && ModuleConfig.load(view.getContext()).mbackNavigationEnabled) {
            applyConfiguredPillSize(
                    view,
                    FlymeStatusBarSizer.loadMBackConfig(view.getContext()));
            view.invalidate();
        }
    }

    public static boolean launchConfiguredIntent(Context context, String intentUri) {
        if (context == null || intentUri == null) {
            return false;
        }
        try {
            Intent intent = buildConfiguredIntent(intentUri);
            if (intent == null) {
                return false;
            }
            Context launchContext = context.getApplicationContext() != null
                    ? context.getApplicationContext()
                    : context;
            launchContext.startActivity(intent);
            return true;
        } catch (Throwable t) {
            OneStepFlowLog.warn("gesture_intent_dispatch_failed", "source=mback", t);
            return false;
        }
    }

    public static Intent buildConfiguredIntent(String intentUri) throws Exception {
        if (intentUri == null) {
            return null;
        }
        String raw = intentUri.trim();
        if (raw.isEmpty()) {
            return null;
        }
        Intent intent;
        if (raw.startsWith("intent:") || raw.contains("#Intent;")) {
            intent = Intent.parseUri(raw, Intent.URI_INTENT_SCHEME);
        } else {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(raw));
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    public static void hidePillView(View view) {
        if (view == null) {
            return;
        }
        view.setAlpha(0f);
        view.invalidate();
    }

    private static boolean drawConfiguredPill(
            View view,
            Canvas canvas,
            FlymeStatusBarSizer.MBackConfigSnapshot config) {
        if (view == null
                || canvas == null
                || config == null
                || !config.enabled
                || (config.mbackPillLength < 0 && config.mbackPillThickness < 0)) {
            return false;
        }
        Object paintObject = readField(view, "mPaint");
        if (!(paintObject instanceof Paint)) {
            return false;
        }
        float width = config.mbackPillLength < 0
                ? view.getWidth() - view.getPaddingStart() - view.getPaddingEnd()
                : dp(view.getContext(), config.mbackPillLength);
        Object radiusObject = readField(view, "mRadius");
        float height = config.mbackPillThickness >= 0
                ? dp(view.getContext(), config.mbackPillThickness)
                : radiusObject instanceof Number
                        ? ((Number) radiusObject).floatValue() * 2f
                        : dp(view.getContext(), 3);
        width = Math.max(0f, Math.min(view.getWidth(), width));
        height = Math.max(0f, Math.min(view.getHeight(), height));
        float left = (view.getWidth() - width) / 2f;
        float top = (view.getHeight() - height) / 2f;
        canvas.drawRoundRect(left, top, left + width, top + height,
                height / 2f, height / 2f, (Paint) paintObject);
        return true;
    }

    private static void applyConfiguredPillSize(
            View view,
            FlymeStatusBarSizer.MBackConfigSnapshot config) {
        if (view == null || config == null || view.getLayoutParams() == null) {
            return;
        }
        int width = getDimension(view.getContext(), "navigation_key_mback_width", -1);
        if (config.enabled && config.mbackPillLength >= 0) {
            width = Math.max(0, dp(view.getContext(), config.mbackPillLength));
            if (config.mbackPillInteractionSyncEnabled) {
                width += getDimension(view.getContext(), "navigation_key_mback_padding", 0) * 2;
            }
        }
        int height = config.enabled
                && config.mbackPillInteractionSyncEnabled
                && config.mbackPillThickness >= 0
                ? Math.max(0,
                        getDimension(view.getContext(), "navigation_key_mback_height", 0)
                                + dp(view.getContext(), config.mbackPillThickness)
                                - getSystemPillThickness(view))
                : ViewGroup.LayoutParams.MATCH_PARENT;
        ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        boolean changed = false;
        if (width >= 0 && layoutParams.width != width) {
            layoutParams.width = width;
            changed = true;
        }
        if (layoutParams.height != height) {
            layoutParams.height = height;
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(layoutParams);
        }
        Object ripple = readField(view, "mRipple");
        int rippleWidth = config.enabled
                && config.mbackPillInteractionSyncEnabled
                && config.mbackPillLength >= 0
                ? width
                : getDimension(view.getContext(), "key_button_ripple_max_width", -1);
        if (rippleWidth >= 0) {
            writeField(ripple, "mMaxWidth", rippleWidth);
        }
    }

    private static int getDimension(Context context, String name, int fallback) {
        if (context == null) {
            return fallback;
        }
        int id = context.getResources().getIdentifier(
                name,
                "dimen",
                context.getPackageName());
        return id == 0 ? fallback : context.getResources().getDimensionPixelSize(id);
    }

    private static int getSystemPillThickness(View view) {
        Object radius = readField(view, "mRadius");
        return radius instanceof Number
                ? Math.round(((Number) radius).floatValue() * 2f)
                : dp(view.getContext(), 3);
    }

    public static void applyNavBarTransparency(Object transitions) {
        Context context = getNavBarTransitionsContext(transitions);
        if (context == null) {
            return;
        }
        FlymeStatusBarSizer.MBackConfigSnapshot config =
                FlymeStatusBarSizer.loadMBackConfig(context);
        if (!config.enabled || !config.mbackNavBarTransparent) {
            return;
        }
        View navBarView = getNavBarTransitionsView(transitions);
        if (navBarView == null) {
            return;
        }
        Drawable background = navBarView.getBackground();
        if (background != null) {
            background.setAlpha(0);
        }
        Object barBackground = readField(transitions, "mBarBackground");
        if (barBackground instanceof Drawable) {
            ((Drawable) barBackground).setAlpha(0);
        }
        navBarView.invalidate();
    }

    public static Object overrideInsetsFrameProviders(Object result, Context context) {
        if (result == null || context == null) {
            return result;
        }
        Class<?> resultClass = result.getClass();
        Class<?> componentType = resultClass.getComponentType();
        if (!resultClass.isArray()
                || componentType == null
                || !"android.view.InsetsFrameProvider".equals(componentType.getName())) {
            return result;
        }
        FlymeStatusBarSizer.MBackConfigSnapshot config =
                FlymeStatusBarSizer.loadMBackConfig(context);
        if (!config.enabled || config.mbackInsetSize < 0) {
            return result;
        }
        int bottomInsetPx = Math.max(0, dp(context, config.mbackInsetSize));
        int providerCount = Array.getLength(result);
        if (providerCount > 0) {
            setInsetsFrameProviderInsetsSize(Array.get(result, 0), Insets.of(0, 0, 0, bottomInsetPx));
        }
        if (providerCount > 2) {
            setInsetsFrameProviderInsetsSize(Array.get(result, 2), Insets.of(0, 0, 0, bottomInsetPx));
        }
        return result;
    }

    public static void applyNavBarHeightOverride(Object layoutParamsObject, Object navigationBar) {
        if (!(layoutParamsObject instanceof WindowManager.LayoutParams)) {
            return;
        }
        Context context = asContext(readField(navigationBar, "mContext"));
        if (context == null) {
            return;
        }
        FlymeStatusBarSizer.MBackConfigSnapshot config =
                FlymeStatusBarSizer.loadMBackConfig(context);
        if (!config.enabled || config.mbackNavBarHeight < 0) {
            return;
        }
        WindowManager.LayoutParams layoutParams = (WindowManager.LayoutParams) layoutParamsObject;
        if (layoutParams.gravity != Gravity.BOTTOM || layoutParams.height <= 0) {
            return;
        }
        layoutParams.height = Math.max(1, dp(context, config.mbackNavBarHeight));
    }

    private static int dp(Context context, int value) {
        if (context == null) {
            return value;
        }
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static View getNavBarTransitionsView(Object transitions) {
        Object value = readField(transitions, "mView");
        return value instanceof View ? (View) value : null;
    }

    private static Context getNavBarTransitionsContext(Object transitions) {
        View view = getNavBarTransitionsView(transitions);
        return view == null ? null : view.getContext();
    }

    private static Context asContext(Object value) {
        return value instanceof Context ? (Context) value : null;
    }

    private static Object readField(Object target, String name) {
        if (target == null || name == null) {
            return null;
        }
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field field = clazz.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                clazz = clazz.getSuperclass();
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    private static void setInsetsFrameProviderInsetsSize(Object provider, Insets insets) {
        if (provider == null || insets == null) {
            return;
        }
        try {
            Method method = provider.getClass().getDeclaredMethod("setInsetsSize", Insets.class);
            method.setAccessible(true);
            method.invoke(provider, insets);
        } catch (Throwable ignored) {
        }
    }

    private static void hookLongTouchIntent(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.actions.NavBarActionsConfig",
                    false,
                    loader);
            Method cancelMethod = clazz.getDeclaredMethod("requestCancelTISSwipeUp", String.class);
            cancelMethod.setAccessible(true);
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"helpStartAI".equals(method.getName())) {
                    continue;
                }
                Class<?>[] parameterTypes = method.getParameterTypes();
                if (parameterTypes.length != 2
                        || parameterTypes[0] != Context.class
                        || parameterTypes[1] != String.class) {
                    continue;
                }
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Context context = (Context) chain.getArg(0);
                    String fromWhere = (String) chain.getArg(1);
                    if (shouldShowStarApps(context, fromWhere)) {
                        View anchor = resolveMBackButtonAnchor();
                        if (anchor == null) {
                            return chain.proceed();
                        }
                        suppressMBackController(anchor);
                        cancelPendingMBackLongTouch(loader);
                        requestCancelSwipeUp(cancelMethod, "show mback star apps from " + fromWhere);
                        anchor.post(() -> MBackStarOverlayBridge.show(anchor));
                        return null;
                    }
                    if (shouldShowClockPopup(context, fromWhere)) {
                        View anchor = resolveMBackButtonAnchor();
                        if (anchor == null) {
                            return chain.proceed();
                        }
                        try {
                            cancelMethod.invoke(null, "show mback clock popup from " + fromWhere);
                        } catch (Throwable ignored) {
                        }
                        anchor.post(() -> ClockDetailPopupBridge.showFromMBack(anchor));
                        return null;
                    }
                    String intentUri = resolveLongTouchIntentUri(context, fromWhere);
                    if (intentUri == null) {
                        return chain.proceed();
                    }
                    try {
                        cancelMethod.invoke(null, "launch mback long touch intent from " + fromWhere);
                    } catch (Throwable ignored) {
                    }
                    if (launchConfiguredIntent(context, intentUri)) {
                        return null;
                    }
                    return chain.proceed();
                });
                return;
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack long touch intent", t);
        }
    }

    private static void requestCancelSwipeUp(Method cancelMethod, String reason) {
        if (cancelMethod != null) {
            try {
                cancelMethod.invoke(null, reason);
            } catch (Throwable ignored) {
            }
        }
        try {
            ClassLoader loader = cancelMethod != null
                    ? cancelMethod.getDeclaringClass().getClassLoader()
                    : MBackHooks.class.getClassLoader();
            Class<?> dependencyClass = Class.forName("com.android.systemui.Dependency", false, loader);
            Method getMethod = dependencyClass.getDeclaredMethod("get", Class.class);
            getMethod.setAccessible(true);
            String[] serviceNames = {
                    "com.android.systemui.recents.LauncherProxyService",
                    "com.android.systemui.recents.OverviewProxyService"
            };
            for (String serviceName : serviceNames) {
                try {
                    Class<?> proxyServiceClass = Class.forName(serviceName, false, loader);
                    Object proxyService = getMethod.invoke(null, proxyServiceClass);
                    if (proxyService == null) continue;
                    Method getProxyMethod = proxyServiceClass.getDeclaredMethod("getProxy");
                    getProxyMethod.setAccessible(true);
                    Object proxy = getProxyMethod.invoke(proxyService);
                    if (proxy == null) continue;
                    Method requestCancelSwipeUpMethod = proxy.getClass().getMethod("requestCancelSwipeUp");
                    requestCancelSwipeUpMethod.setAccessible(true);
                    requestCancelSwipeUpMethod.invoke(proxy);
                    break;
                } catch (ClassNotFoundException | NoSuchMethodException ignored) {
                    // Try the service name used by the other SystemUI generation.
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void hookMBackControllerTouch(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.MBackButtonController",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("handleTouch", MotionEvent.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                MotionEvent motionEvent = chain.getArg(0) instanceof MotionEvent
                        ? (MotionEvent) chain.getArg(0)
                        : null;
                if (MBackStarOverlayBridge.dispatchMBackMotionEvent(motionEvent)) {
                    suppressMBackController(chain.getThisObject());
                    return true;
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack controller touch", t);
        }
    }

    private static void hookMBackMotionEvents(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.actions.NavBarMBackLongTouchHelper",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(
                    "onMotionEventFromMBackButton",
                    MotionEvent.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                MotionEvent motionEvent = chain.getArg(0) instanceof MotionEvent
                        ? (MotionEvent) chain.getArg(0)
                        : null;
                if (MBackStarOverlayBridge.dispatchMBackMotionEvent(motionEvent)) {
                    return null;
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack motion events", t);
        }
    }

    private static void hookMBackTouchArea(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.NavBarExt",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(
                    "isEventInMBackBtnAreaAndAllowed",
                    MotionEvent.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object target = chain.getThisObject();
                Context context = asContext(readField(target, "mContext"));
                if (context == null) {
                    return chain.proceed();
                }
                FlymeStatusBarSizer.MBackConfigSnapshot config =
                        FlymeStatusBarSizer.loadMBackConfig(context);
                if (!config.enabled || !config.mbackPillInteractionSyncEnabled
                        || (config.mbackPillLength < 0 && config.mbackPillThickness < 0)) {
                    return chain.proceed();
                }
                MotionEvent event = chain.getArg(0) instanceof MotionEvent
                        ? (MotionEvent) chain.getArg(0)
                        : null;
                View view = resolveMBackButtonAnchor();
                if (event == null || view == null) {
                    return chain.proceed();
                }
                Object oldWidth = readField(target, "mMBackBtnWidth");
                Object oldHeight = readField(target, "mMBackBtnHeight");
                if (config.mbackPillLength >= 0) {
                    writeField(target, "mMBackBtnWidth",
                            (float) (dp(context, config.mbackPillLength)
                                    + getDimension(context, "navigation_key_mback_padding", 0) * 2));
                }
                if (config.mbackPillThickness >= 0 && oldHeight instanceof Number) {
                    writeField(target, "mMBackBtnHeight",
                            ((Number) oldHeight).floatValue()
                                    + dp(context, config.mbackPillThickness)
                                    - getSystemPillThickness(view));
                }
                try {
                    return chain.proceed();
                } finally {
                    writeField(target, "mMBackBtnWidth", oldWidth);
                    writeField(target, "mMBackBtnHeight", oldHeight);
                }
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack touch area", t);
        }
    }

    private static void hookNavBarPressureEvents(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.NavBarExt",
                    false,
                    loader);
            for (String methodName : new String[]{"onPressureDown", "onPressureUp"}) {
                Method method = clazz.getDeclaredMethod(methodName);
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    if (MBackStarOverlayBridge.isActive()) {
                        return null;
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack pressure events", t);
        }
    }

    private static void suppressMBackController(Object target) {
        Object controller = target instanceof View ? readField(target, "mMBackButtonController") : target;
        if (controller == null) {
            return;
        }
        Object handlerObject = readField(controller, "mHandler");
        if (handlerObject instanceof Handler) {
            Handler handler = (Handler) handlerObject;
            handler.removeMessages(5);
            handler.removeMessages(6);
            handler.removeMessages(7);
        }
        writeField(controller, "mTouchEventDown", false);
        writeField(controller, "mIsLongClick", true);
        writeField(controller, "mTouchFlag", 0);
        try {
            Class<?> configClass = Class.forName(
                    "com.flyme.systemui.navigationbar.actions.NavBarActionsConfig",
                    false,
                    controller.getClass().getClassLoader());
            Field field = configClass.getDeclaredField("needCancelThisFingerprintForMBack");
            field.setAccessible(true);
            field.setBoolean(null, true);
        } catch (Throwable ignored) {
        }
    }

    private static void cancelPendingMBackLongTouch(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.actions.NavBarMBackLongTouchHelper",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("cancelAnyPendingLongTouch");
            method.setAccessible(true);
            method.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    private static void writeField(Object target, String name, Object value) {
        if (target == null || name == null) {
            return;
        }
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field field = clazz.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                clazz = clazz.getSuperclass();
            } catch (Throwable ignored) {
                return;
            }
        }
    }

    private static void hookMBackButton(FlymeStatusBarSizer module, ClassLoader loader, boolean customizePill) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.navigationbar.MBackButtonView",
                    false,
                    loader);
            for (Method method : clazz.getDeclaredMethods()) {
                String name = method.getName();
                boolean tracksAnchor = "onAttachedToWindow".equals(name);
                boolean changesPill = customizePill && ("onDraw".equals(name)
                        || "setDarkIntensity".equals(name) || "updateResources".equals(name));
                if (!tracksAnchor && !changesPill) continue;
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Object thisObject = chain.getThisObject();
                    if (!(thisObject instanceof View)) {
                        return chain.proceed();
                    }
                    View view = (View) thisObject;
                    rememberMBackButton(view);
                    if (!customizePill) return chain.proceed();
                    FlymeStatusBarSizer.MBackConfigSnapshot config =
                            FlymeStatusBarSizer.loadMBackConfig(view.getContext());
                    if ("onDraw".equals(name)) {
                        if (config.enabled && config.mbackHidePill) {
                            return null;
                        }
                        Canvas canvas = chain.getArg(0) instanceof Canvas
                                ? (Canvas) chain.getArg(0)
                                : null;
                        return drawConfiguredPill(view, canvas, config) ? null : chain.proceed();
                    }
                    Object result = chain.proceed();
                    applyConfiguredPillSize(view, config);
                    if (config.enabled && config.mbackHidePill) {
                        hidePillView(view);
                    }
                    return result;
                });
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack pill visibility", t);
        }
    }

    private static void hookNavBarTransparency(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.navigationbar.views.NavigationBarTransitions",
                    false,
                    loader);
            for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
                constructor.setAccessible(true);
                module.intercept(constructor, chain -> {
                    Object result = chain.proceed();
                    applyNavBarTransparency(chain.getThisObject());
                    return result;
                });
            }
            for (Method method : clazz.getDeclaredMethods()) {
                String name = method.getName();
                Class<?>[] parameterTypes = method.getParameterTypes();
                boolean backgroundAlphaMethod = "setBackgroundOverrideAlpha".equals(name)
                        && parameterTypes.length == 1
                        && parameterTypes[0] == float.class;
                boolean transitionMethod = "onTransition".equals(name)
                        && parameterTypes.length == 3
                        && parameterTypes[0] == int.class
                        && parameterTypes[1] == int.class
                        && parameterTypes[2] == boolean.class;
                if (!backgroundAlphaMethod && !transitionMethod) {
                    continue;
                }
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Object result = chain.proceed();
                    applyNavBarTransparency(chain.getThisObject());
                    return result;
                });
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack nav bar transparency", t);
        }
    }

    private static void hookInsetOverride(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.navigationbar.views.NavigationBar",
                    false,
                    loader);
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"getInsetsFrameProvider".equals(method.getName())) {
                    continue;
                }
                Class<?>[] parameterTypes = method.getParameterTypes();
                Class<?> returnType = method.getReturnType();
                if (parameterTypes.length != 2
                        || parameterTypes[0] != int.class
                        || parameterTypes[1] != Context.class
                        || !returnType.isArray()
                        || returnType.getComponentType() == null
                        || !"android.view.InsetsFrameProvider".equals(returnType.getComponentType().getName())) {
                    continue;
                }
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Object result = chain.proceed();
                    Context context = chain.getArg(1) instanceof Context
                            ? (Context) chain.getArg(1)
                            : null;
                    return overrideInsetsFrameProviders(result, context);
                });
                return;
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack inset override", t);
        }
    }

    private static void hookNavBarHeight(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.navigationbar.views.NavigationBar",
                    false,
                    loader);
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"getBarLayoutParamsForRotation".equals(method.getName())) {
                    continue;
                }
                Class<?>[] parameterTypes = method.getParameterTypes();
                if (parameterTypes.length != 1
                        || parameterTypes[0] != int.class
                        || !WindowManager.LayoutParams.class.equals(method.getReturnType())) {
                    continue;
                }
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Object result = chain.proceed();
                    applyNavBarHeightOverride(result, chain.getThisObject());
                    return result;
                });
                return;
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logMBackWarning("Failed to hook mBack nav bar height", t);
        }
    }
}
