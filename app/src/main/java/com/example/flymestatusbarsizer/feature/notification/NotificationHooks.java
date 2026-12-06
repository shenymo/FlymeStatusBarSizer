package com.example.flymestatusbarsizer.feature.notification;

import static com.example.flymestatusbarsizer.status.HookStatusReporter.installIf;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipBundleStore;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipBundleSync;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipIconLibrary;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipIconMode;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipIconRule;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class NotificationHooks {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String PACKAGE_ANDROID = "android";
    private static final String FLYME_STATUS_BAR_ICON_UTILS =
            "com.flyme.systemui.statusbar.policy.FlymeStatusBarIconUtils";
    private static final String MEDIA_CAROUSE_TRANSITION_LAYOUT =
            "com.flyme.systemui.media.controls.ui.view.MediaCarouseTransitionLayout";
    private static final String MEDIA_CONTROL_PANEL =
            "com.android.systemui.media.controls.ui.controller.MediaControlPanel";
    private static final String MEDIA_VIEW_HOLDER =
            "com.android.systemui.media.controls.ui.view.MediaViewHolder";
    private static final String ACTIVATABLE_NOTIFICATION_VIEW =
            "com.android.systemui.statusbar.notification.row.ActivatableNotificationView";
    private static final String NOTIFICATION_CONTENT_VIEW =
            "com.android.systemui.statusbar.notification.row.NotificationContentView";
    private static final String NOTIFICATION_GROUP_COLLAPSE_CONTAINER =
            "com.flyme.notification.view.NotificationGroupCollapseContainer";
    private static final String LANDSCAPE_HEADS_UP_NOTIFICATION_VIEW =
            "com.flyme.notification.view.LandscapeHeadsUpNotificationView";
    private static final String FLYME_MARQUEE_TICKER =
            "com.flyme.systemui.statusbar.ticker.MarqueeTicker";
    private static final String EXTRA_NOTIFICATION_APP_ICON_REPLACED =
            "flyme_status_bar_sizer_notification_app_icon_replaced";
    private static final int DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP = 20;
    private static final int DEFAULT_NOTIFICATION_APP_ICON_INSET_DP = 1;
    private static final int MAX_RENDERED_NOTIFICATION_APP_ICON_CACHE_SIZE = 64;
    private static final int NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_LIGHT = 1;
    private static final int NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_DARK = 2;

    private static volatile Method flymeGetApplicationIconMethod;
    private static volatile Method flymeClearApplicationIconCacheMethod;
    private static volatile int LAST_NOTIFICATION_APP_ICON_VIEW_REFRESH_NIGHT = -1;
    /**
     * Decoded ANIP override map plus the raw value it came from. The raw string doubles as the cache
     * key, so a settings change is picked up without any explicit invalidation.
     */
    private static final Object ANIP_OVERRIDE_CACHE_LOCK = new Object();
    private static Map<String, Integer> ANIP_OVERRIDE_CACHE = java.util.Collections.emptyMap();
    private static String ANIP_OVERRIDE_CACHE_SOURCE = SettingsStore.DEFAULT_ANIP_ICON_MODE;
    /** Resolved downloaded-bundle directory, cached per process; see {@link #resolveAnipBundleDirectory}. */
    private static final Object ANIP_BUNDLE_LOCK = new Object();
    private static boolean ANIP_BUNDLE_RESOLVED;
    private static java.io.File ANIP_BUNDLE_DIRECTORY;
    /**
     * Diagnostic switch for the ANIP decision trace; see {@link #logAnipProbe}.
     *
     * <p>Off in normal builds: the trace writes a warning per package every few seconds, which is
     * useful when a specific application does not pick up its ANIP artwork but noisy otherwise.
     */
    private static final boolean ANIP_PROBE_ENABLED = false;
    private static final long ANIP_PROBE_INTERVAL_MS = 5_000L;
    private static final Object ANIP_PROBE_LOCK = new Object();
    private static final Map<String, Long> ANIP_PROBE_LAST = new java.util.HashMap<>();
    /** Views that currently carry artwork this module painted, so a colour change can refresh them. */
    private static final java.util.Set<View> ANIP_TRACKED_ICON_VIEWS =
            java.util.Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    private static volatile int lastNotifiedIconTint = Integer.MIN_VALUE;
    private static volatile int LAST_STATUS_BAR_ICON_TINT = 0;
    private static volatile int LAST_KEYGUARD_STATUS_BAR_ICON_TINT = 0;
    private static volatile int LAST_STATUS_BAR_STATE = 0;
    private static volatile boolean LAST_NOTIFICATION_SHADE_EXPANDED;

    private static final WeakHashMap<View, Boolean> NOTIFICATION_APP_ICON_RESTORE_GUARDS =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> NOTIFICATION_APP_ICON_APPLY_GUARDS =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> NOTIFICATION_APP_ICON_TINT_CLEAR_GUARDS =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> NOTIFICATION_APP_ICON_ACTIVE_STATES =
            new WeakHashMap<>();
    private static final WeakHashMap<View, NotificationAppIconTintState>
            NOTIFICATION_APP_ICON_TINT_STATES = new WeakHashMap<>();
    private static final WeakHashMap<View, NotificationAppIconViewSignature>
            NOTIFICATION_APP_ICON_LAST_SIGNATURES = new WeakHashMap<>();
    private static final WeakHashMap<View, RenderedNotificationAppIcon> NOTIFICATION_APP_ICON_LAST_RENDERED_ICONS =
            new WeakHashMap<>();
    private static final WeakHashMap<Object, Integer> NOTIFICATION_TICKER_ICON_SOURCES =
            new WeakHashMap<>();
    private static final WeakHashMap<TextView, ColorStateList> NOTIFICATION_TEXT_COLOR_STATES =
            new WeakHashMap<>();
    private static final WeakHashMap<TextView, Boolean> NOTIFICATION_TEXT_APPLY_GUARDS =
            new WeakHashMap<>();
    private static final WeakHashMap<TextView, Boolean> NOTIFICATION_TEXT_FOLLOW_VIEWS =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Integer> NOTIFICATION_TEXT_FOLLOW_ROOTS =
            new WeakHashMap<>();
    private static final HashMap<String, Boolean> NOTIFICATION_APP_ICON_ELIGIBILITY_CACHE =
            new HashMap<>();
    private static final LinkedHashMap<NotificationAppIconViewSignature, CachedNotificationAppIcon>
            RENDERED_NOTIFICATION_APP_ICON_CACHE =
            new LinkedHashMap<NotificationAppIconViewSignature, CachedNotificationAppIcon>(
                    MAX_RENDERED_NOTIFICATION_APP_ICON_CACHE_SIZE,
                    0.75f,
                    true) {
                @Override
                protected boolean removeEldestEntry(
                        Map.Entry<NotificationAppIconViewSignature, CachedNotificationAppIcon> eldest) {
                    return size() > MAX_RENDERED_NOTIFICATION_APP_ICON_CACHE_SIZE;
                }
            };
    private static boolean notificationTextFollowRefreshScheduled;
    private static final Handler NOTIFICATION_TEXT_HANDLER = new Handler(Looper.getMainLooper());
    private static final Runnable NOTIFICATION_TEXT_REFRESH = () -> {
        synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
            notificationTextFollowRefreshScheduled = false;
        }
        refreshNotificationTextFollowStatusBar();
    };

    private NotificationHooks() {
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader, ModuleConfig config) {
        if (module == null || loader == null) {
            return;
        }
        installIf("notificationTextTint", config,
                c -> c.notificationSystemBlurOnlyEnabled && c.notificationTextFollowStatusBarEnabled, () -> {
            hookNotificationTextTintDispatcher(module, loader);
            hookNotificationTextViewTint(module);
            hookNotificationContentUpdateTextTint(module, loader);
            hookLiveNotificationTextTint(module, loader);
            hookLandscapeHeadsUpNotificationTextTint(module, loader);
            hookNotificationStatusBarTint(module, loader);
            hookNotificationShadeState(module, loader);
        });
        installIf("notificationCorners", config, c -> c.notificationCardCornerRadiusEnabled,
                () -> hookNotificationCardCornerRadius(module, loader));
        installIf("notificationBlurMask", config,
                c -> c.notificationCardCornerRadiusEnabled || c.notificationSystemBlurOnlyEnabled,
                () -> hookNotificationBlurMask(module, loader));
        installIf("notificationBlur", config, c -> c.notificationSystemBlurOnlyEnabled,
                () -> hookNotificationSystemBlurOnly(module, loader));
        installIf("notificationAppIcons", config, c -> c.notificationAppIconEnabled,
                () -> hookNotificationAppIcons(module, loader));
    }

    public static void clearNotificationAppIconTintIfNeeded(Object target) {
        if (!(target instanceof ImageView)) {
            return;
        }
        ImageView view = (ImageView) target;
        if (!isNotificationAppIconTintClearCandidate(view)) {
            return;
        }
        try {
            if (!shouldKeepNotificationAppIconOriginalColors(view)) {
                return;
            }
            synchronized (NOTIFICATION_APP_ICON_TINT_CLEAR_GUARDS) {
                if (Boolean.TRUE.equals(NOTIFICATION_APP_ICON_TINT_CLEAR_GUARDS.get(view))) {
                    return;
                }
                NOTIFICATION_APP_ICON_TINT_CLEAR_GUARDS.put(view, Boolean.TRUE);
            }
            try {
                rememberNotificationAppIconTintState(view);
                clearDrawableColorState(view.getDrawable());
                if (view.getImageTintList() != null) {
                    view.setImageTintList((ColorStateList) null);
                }
                if (view.getColorFilter() != null) {
                    view.setColorFilter((ColorFilter) null);
                }
            } finally {
                synchronized (NOTIFICATION_APP_ICON_TINT_CLEAR_GUARDS) {
                    NOTIFICATION_APP_ICON_TINT_CLEAR_GUARDS.remove(view);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void applyNotificationStatusBarIconDrawable(Object target) {
        if (!(target instanceof ImageView)) {
            return;
        }
        ImageView view = (ImageView) target;
        synchronized (NOTIFICATION_APP_ICON_APPLY_GUARDS) {
            if (Boolean.TRUE.equals(NOTIFICATION_APP_ICON_APPLY_GUARDS.get(view))) {
                return;
            }
            NOTIFICATION_APP_ICON_APPLY_GUARDS.put(view, Boolean.TRUE);
        }
        try {
            NotificationAppIconBinding binding = resolveNotificationAppIconBinding(view);
            if (binding == null) {
                if (restoreNotificationStatusBarIconDrawableIfNeeded(view)) {
                    return;
                }
                clearNotificationAppIconReplacementState(
                        view,
                        resolveNotificationViewNotification(view));
                applyNotificationStatusBarIconViewStyle(view);
                return;
            }
            markNotificationAppIconReplacement(binding.notification, true);
            setNotificationAppIconActive(view, true);
            RenderedNotificationAppIcon renderedIcon =
                    getReusableNotificationAppIcon(view, binding.signature);
            if (renderedIcon == null) {
                renderedIcon = resolveNotificationStatusBarIconDrawable(view, binding);
            }
            if (renderedIcon == null || renderedIcon.drawable == null) {
                clearNotificationAppIconReplacementState(view, binding.notification);
                applyNotificationStatusBarIconViewStyle(view);
                return;
            }
            applyRenderedNotificationAppIcon(view, renderedIcon);
            rememberNotificationAppIconRenderState(view, binding.signature, renderedIcon);
            applyNotificationStatusBarIconViewStyle(view);
        } catch (Throwable ignored) {
        } finally {
            synchronized (NOTIFICATION_APP_ICON_APPLY_GUARDS) {
                NOTIFICATION_APP_ICON_APPLY_GUARDS.remove(view);
            }
        }
    }

    public static void refreshNotificationAppIconsForUiModeChange() {
        Context context = FlymeStatusBarSizer.getSystemUiContextCompat();
        if (context != null) {
            clearFlymeNotificationAppIconCache(context);
        }
        clearRenderedNotificationAppIconCache();
        ArrayList<View> views = FlymeStatusBarSizer.getTrackedStatusBarIconViewsSnapshot();
        for (View view : views) {
            if (!(view instanceof ImageView) || !isNotificationBackedStatusBarIconView(view)) {
                continue;
            }
            applyNotificationStatusBarIconDrawable(view);
        }
    }

    public static void refreshNotificationTextFollowStatusBarForTintChange(Object anchor) {
        scheduleNotificationTextFollowStatusBarRefresh(anchor);
    }

    public static void clearRenderedNotificationAppIconCache() {
        synchronized (ANIP_BUNDLE_LOCK) {
            // A bundle may have been installed since the last lookup.
            ANIP_BUNDLE_RESOLVED = false;
            ANIP_BUNDLE_DIRECTORY = null;
        }
        synchronized (RENDERED_NOTIFICATION_APP_ICON_CACHE) {
            RENDERED_NOTIFICATION_APP_ICON_CACHE.clear();
        }
        synchronized (NOTIFICATION_APP_ICON_LAST_SIGNATURES) {
            NOTIFICATION_APP_ICON_LAST_SIGNATURES.clear();
            NOTIFICATION_APP_ICON_LAST_RENDERED_ICONS.clear();
        }
    }

    public static void syncAnipBundle() {
        Context context = FlymeStatusBarSizer.getSystemUiContextCompat();
        if (context != null && SYSTEM_UI.equals(context.getPackageName())) {
            syncAnipBundle(context, ModuleConfig.load(context).anipIconEnabled);
        }
    }

    private static void syncAnipBundle(Context context, boolean allowFirstDownload) {
        AnipBundleSync.get().request(context, ModuleConfig.getRemotePreferences(), allowFirstDownload,
                NotificationHooks::onAnipBundleChanged);
    }

    public static void onAnipBundleChanged() {
        new Handler(Looper.getMainLooper()).post(() -> {
            AnipIconLibrary.get().invalidate();
            // Includes views still showing desktop artwork after the first download.
            refreshNotificationAppIconsForUiModeChange();
        });
    }

    private static void hookNotificationStatusBarTint(FlymeStatusBarSizer module, ClassLoader loader) {
        hookStatusBarDarkReceiverTint(module, loader,
                "com.android.systemui.statusbar.policy.Clock");
        hookStatusBarDarkReceiverTint(module, loader,
                "com.android.systemui.statusbar.pipeline.shared.ui.view.ModernStatusBarView");
        hookStatusBarDarkReceiverTint(module, loader,
                "com.flyme.statusbar.battery.FlymeBatteryMeterView");
        hookStatusBarDarkReceiverTint(module, loader,
                "com.flyme.statusbar.battery.FlymeBatteryTextView");
        hookStatusBarDarkReceiverTint(module, loader,
                "com.flyme.statusbar.connectionRateView.ConnectionRateView");
        hookKeyguardStatusBarTint(module, loader,
                "com.android.systemui.statusbar.phone.KeyguardStatusBarView");
        hookKeyguardStatusBarTint(module, loader,
                "com.flyme.statusbar.bouncer.KeyguardBouncerStatusBarView");
    }

    private static void hookNotificationAppIcons(FlymeStatusBarSizer module, ClassLoader loader) {
        hookNotificationIconTint(module, loader);
        hookNotificationStatusBarIconUpdate(module, loader);
        hookNotificationTickerIcons(module, loader);
    }

    private static void hookNotificationTickerIcons(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(FLYME_MARQUEE_TICKER, false, loader);
            Method method = clazz.getDeclaredMethod("addEntry", StatusBarNotification.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                Object notification = chain.getArg(0);
                if (notification instanceof StatusBarNotification) {
                    refreshNotificationTickerIcon(
                            chain.getThisObject(), (StatusBarNotification) notification);
                }
                applyNotificationTickerIconTintPolicy(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification ticker icons", t);
        }
        try {
            Class<?> clazz = Class.forName(FLYME_MARQUEE_TICKER, false, loader);
            Method darkChanged = clazz.getDeclaredMethod(
                    "onDarkChanged", ArrayList.class, float.class, int.class);
            darkChanged.setAccessible(true);
            module.intercept(darkChanged, chain -> {
                Object result = chain.proceed();
                applyNotificationTickerIconTintPolicy(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification ticker tint", t);
        }
        try {
            Class<?> advanceClass = Class.forName(FLYME_MARQUEE_TICKER + "$6", false, loader);
            Method advance = advanceClass.getDeclaredMethod("run");
            advance.setAccessible(true);
            module.intercept(advance, chain -> {
                Object result = chain.proceed();
                Object ticker = FlymeStatusBarSizer.getFieldCompat(
                        chain.getThisObject(), "this$0");
                applyNotificationTickerIconTintPolicy(ticker);
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification ticker advance", t);
        }
    }

    private static void refreshNotificationTickerIcon(
            Object ticker, StatusBarNotification notification) {
        Object segmentsValue = FlymeStatusBarSizer.getFieldCompat(ticker, "mSegments");
        Object switcherValue = FlymeStatusBarSizer.getFieldCompat(ticker, "mIconSwitcher");
        Object currentView = FlymeStatusBarSizer.invokeNoArgCompat(switcherValue, "getCurrentView");
        if (!(segmentsValue instanceof java.util.List) || !(currentView instanceof ImageView)) {
            return;
        }
        ImageView iconView = (ImageView) currentView;
        java.util.List<?> segments = (java.util.List<?>) segmentsValue;
        for (Object segment : segments) {
            Object notificationValue = FlymeStatusBarSizer.getFieldCompat(segment, "notification");
            if (!(notificationValue instanceof StatusBarNotification)
                    || !notification.getKey().equals(
                            ((StatusBarNotification) notificationValue).getKey())) {
                continue;
            }
            NotificationAppIconBinding binding = resolveNotificationAppIconBinding(
                    iconView, notification);
            if (binding != null) {
                RenderedNotificationAppIcon renderedIcon =
                        resolveNotificationStatusBarIconDrawable(iconView, binding);
                if (renderedIcon != null && renderedIcon.drawable != null) {
                    FlymeStatusBarSizer.setFieldCompat(segment, "icon", renderedIcon.drawable);
                    synchronized (NOTIFICATION_TICKER_ICON_SOURCES) {
                        NOTIFICATION_TICKER_ICON_SOURCES.put(segment, renderedIcon.iconSource);
                    }
                    Object currentTicker = FlymeStatusBarSizer.getFieldCompat(ticker, "mCurrentTicker");
                    if (FlymeStatusBarSizer.getFieldCompat(currentTicker, "mSegment") == segment) {
                        iconView.setImageDrawable(renderedIcon.drawable);
                    }
                }
            }
            return;
        }
    }

    private static void applyNotificationTickerIconTintPolicy(Object ticker) {
        Object currentTicker = FlymeStatusBarSizer.getFieldCompat(ticker, "mCurrentTicker");
        Object segment = FlymeStatusBarSizer.getFieldCompat(currentTicker, "mSegment");
        Object switcher = FlymeStatusBarSizer.getFieldCompat(ticker, "mIconSwitcher");
        Object currentView = FlymeStatusBarSizer.invokeNoArgCompat(switcher, "getCurrentView");
        if (!(currentView instanceof ImageView)) {
            return;
        }
        ImageView iconView = (ImageView) currentView;
        Integer iconSource;
        synchronized (NOTIFICATION_TICKER_ICON_SOURCES) {
            iconSource = NOTIFICATION_TICKER_ICON_SOURCES.get(segment);
        }
        if (iconSource == null) {
            setNotificationAppIconActive(iconView, false);
            synchronized (ANIP_TRACKED_ICON_VIEWS) {
                ANIP_TRACKED_ICON_VIEWS.remove(iconView);
            }
            restoreNotificationAppIconTintState(iconView);
            Object tint = FlymeStatusBarSizer.getFieldCompat(ticker, "mCurrentColor");
            if (tint instanceof Integer) {
                iconView.setColorFilter((Integer) tint);
            }
            return;
        }
        setNotificationAppIconActive(iconView, true);
        Drawable drawable = iconView.getDrawable();
        applyRenderedNotificationAppIcon(
                iconView, new RenderedNotificationAppIcon(drawable, null, iconSource));
        if (iconSource != ICON_SOURCE_APPLICATION) {
            Object tint = FlymeStatusBarSizer.getFieldCompat(ticker, "mCurrentColor");
            if (tint instanceof Integer) {
                iconView.setColorFilter((Integer) tint);
            }
        }
    }

    private static void hookKeyguardStatusBarTint(
            FlymeStatusBarSizer module, ClassLoader loader, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            Class<?> tintedIconManager = Class.forName(
                    "com.android.systemui.statusbar.phone.ui.TintedIconManager",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("updateIconsAndTextColors", tintedIconManager);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                if (rememberKeyguardStatusBarViewTint(chain.getThisObject())) {
                    scheduleNotificationTextFollowStatusBarRefresh(chain.getThisObject());
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook keyguard status bar tint: "
                    + className, t);
        }
    }

    private static void hookNotificationShadeState(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.StatusBarStateControllerImpl",
                    false,
                    loader);
            Method stateMethod = clazz.getDeclaredMethod("updateStateAndNotifyListeners", int.class);
            stateMethod.setAccessible(true);
            module.intercept(stateMethod, chain -> {
                Object result = chain.proceed();
                Object state = chain.getArg(0);
                if (state instanceof Integer) {
                    LAST_STATUS_BAR_STATE = (Integer) state;
                    scheduleNotificationTextFollowStatusBarRefresh(chain.getThisObject());
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification keyguard state", t);
        }

        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.shade.ShadeExpansionStateManager",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(
                    "onPanelExpansionChanged",
                    float.class,
                    boolean.class,
                    boolean.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                Object fraction = chain.getArg(0);
                Object expanded = chain.getArg(1);
                boolean isExpanded = Boolean.TRUE.equals(expanded)
                        || (fraction instanceof Float && (Float) fraction > 0f);
                if (LAST_NOTIFICATION_SHADE_EXPANDED != isExpanded) {
                    LAST_NOTIFICATION_SHADE_EXPANDED = isExpanded;
                    scheduleNotificationTextFollowStatusBarRefresh(chain.getThisObject());
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification shade state", t);
        }
    }

    private static void hookStatusBarDarkReceiverTint(
            FlymeStatusBarSizer module, ClassLoader loader, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            Method method = clazz.getDeclaredMethod(
                    "onDarkChanged",
                    ArrayList.class,
                    float.class,
                    int.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (rememberStatusBarDarkChangeTint(target, chain.getArg(0), chain.getArg(2))
                        || rememberStatusBarViewTint(target)) {
                    scheduleNotificationTextFollowStatusBarRefresh(target);
                }
                return result;
            });

            try {
                Method contrastMethod = clazz.getDeclaredMethod(
                        "onDarkChangedWithContrast",
                        ArrayList.class,
                        int.class,
                        int.class);
                contrastMethod.setAccessible(true);
                module.intercept(contrastMethod, chain -> {
                    Object result = chain.proceed();
                    Object target = chain.getThisObject();
                    if (rememberStatusBarDarkChangeTint(target, chain.getArg(0), chain.getArg(1))
                            || rememberStatusBarViewTint(target)) {
                        scheduleNotificationTextFollowStatusBarRefresh(target);
                    }
                    return result;
                });
            } catch (NoSuchMethodException ignored) {
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook status bar tint: "
                    + className, t);
        }
    }

    private static boolean rememberStatusBarDarkChangeTint(
            Object target, Object areasArg, Object tintArg) {
        if (!(target instanceof View) || !(tintArg instanceof Integer)) {
            return false;
        }
        int tint = (Integer) tintArg;
        if (areasArg instanceof Iterable<?> && !isStatusBarViewInTintAreas((View) target,
                (Iterable<?>) areasArg)) {
            tint = Color.WHITE;
        }
        return rememberStatusBarIconTint(tint);
    }

    private static boolean isStatusBarViewInTintAreas(View view, Iterable<?> areas) {
        boolean hasArea = false;
        for (Object area : areas) {
            if (!(area instanceof Rect)) {
                continue;
            }
            hasArea = true;
            if (isStatusBarViewInTintArea(view, (Rect) area)) {
                return true;
            }
        }
        return !hasArea;
    }

    private static boolean isStatusBarViewInTintArea(View view, Rect area) {
        if (area.isEmpty()) {
            return true;
        }
        int width = view.getWidth();
        if (width <= 0 || area.top > 0) {
            return false;
        }
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        int left = location[0];
        int overlap = Math.max(0, Math.min(left + width, area.right) - Math.max(left, area.left));
        return overlap * 2 > width;
    }

    private static void hookNotificationTextTintDispatcher(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.phone.DarkIconDispatcherImpl",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("applyIconTint");
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                if (rememberStatusBarIconTint(chain.getThisObject())) {
                    refreshNotificationTextFollowStatusBarForTintChange(chain.getThisObject());
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification text tint dispatcher",
                    t);
        }
    }

    private static void hookNotificationTextViewTint(FlymeStatusBarSizer module) {
        hookNotificationTextViewSetTextColor(module, int.class);
        hookNotificationTextViewSetTextColor(module, ColorStateList.class);
    }

    private static void hookNotificationContentUpdateTextTint(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("onNotificationUpdated");
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                try {
                    applyUpdatedNotificationTextFollowStatusBar(chain.getThisObject());
                } catch (Throwable ignored) {
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification content text tint",
                    t);
        }
    }

    private static void hookNotificationTextViewSetTextColor(
            FlymeStatusBarSizer module, Class<?> parameterType) {
        try {
            Method method = TextView.class.getDeclaredMethod("setTextColor", parameterType);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof TextView) {
                    if (rememberStatusBarClockTextTint((TextView) target)) {
                        scheduleNotificationTextFollowStatusBarRefresh(target);
                    }
                    applyNotificationTextViewTintIfNeeded((TextView) target);
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification TextView tint",
                    t);
        }
    }

    private static void hookLiveNotificationTextTint(
            FlymeStatusBarSizer module, ClassLoader loader) {
        hookLiveNotificationControllerTextTint(module, loader);
        hookLiveNotificationViewTextTint(module, loader);
    }

    private static void hookLiveNotificationControllerTextTint(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.livenotification.LiveNotificationController",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(
                    "onDarkChanged",
                    ArrayList.class,
                    float.class,
                    int.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                applyLiveNotificationControllerTextTint(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook live notification text tint controller",
                    t);
        }
    }

    private static void hookLiveNotificationViewTextTint(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> viewClass = Class.forName(
                    "com.flyme.statusbar.livenotification.LiveNotificationView",
                    false,
                    loader);
            Class<?> infoClass = Class.forName(
                    "com.android.systemui.shared.livenotification.LiveNotificationInfo",
                    false,
                    loader);
            Method method = viewClass.getDeclaredMethod(
                    "setLiveNotificationInfo",
                    infoClass,
                    boolean.class);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object view = chain.getThisObject();
                if (view instanceof View && shouldLiveNotificationTextFollowStatusBar((View) view)) {
                    Integer textColor = resolveNotificationTextTintColor((View) view);
                    if (textColor != null) {
                        applyLiveNotificationInfoTextTint(chain.getArg(0), textColor);
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook live notification text tint view",
                    t);
        }
    }

    private static void hookLandscapeHeadsUpNotificationTextTint(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> viewClass = Class.forName(
                    "com.flyme.notification.view.LandscapeHeadsUpNotificationView",
                    false,
                    loader);
            Class<?> entryClass = Class.forName(
                    "com.android.systemui.statusbar.notification.collection.NotificationEntry",
                    false,
                    loader);
            Method method = viewClass.getDeclaredMethod("applyInfo", entryClass);
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    applyLandscapeHeadsUpNotificationTextTint((View) target);
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook landscape heads-up notification text tint",
                    t);
        }
    }

    private static void hookNotificationBlurMask(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.notification.row.NotificationBackgroundView",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(
                    "setBlurBackground", boolean.class, int.class, int.class);
            Field blurColor = clazz.getDeclaredField("mBlurColor");
            method.setAccessible(true);
            blurColor.setAccessible(true);
            module.intercept(method, chain -> {
                View view = (View) chain.getThisObject();
                int originalColor = (Integer) chain.getArg(1);
                int originalRadius = (Integer) chain.getArg(2);
                int color = originalColor;
                int radius = originalRadius;
                try {
                    var config = FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
                    applyNotificationTextFollowStatusBar(view, config.notificationTextFollowStatusBarEnabled);
                    if (config.notificationSystemBlurOnlyEnabled) {
                        color = resolveNotificationSystemBlurOnlyColor(view, config);
                    }
                    if (config.notificationCardCornerRadiusEnabled) {
                        radius = notificationCornerRadiusPx(view.getContext(), config);
                    }
                } catch (Throwable t) {
                    FlymeStatusBarSizer.logNotificationWarning(
                            "Failed to apply notification background appearance", t);
                    color = originalColor;
                    radius = originalRadius;
                }
                if (color == originalColor && radius == originalRadius) {
                    return chain.proceed();
                }
                Object result = chain.proceed(new Object[]{chain.getArg(0), color, radius});
                if (color != originalColor) {
                    // Flyme uses this field to restore the blur when the view is reattached.
                    blurColor.setInt(view, originalColor);
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook notification blur mask", t);
        }
    }

    private static void hookNotificationCardCornerRadius(
            FlymeStatusBarSizer module, ClassLoader loader) {
        hookNotificationCornerClass(module, loader, ACTIVATABLE_NOTIFICATION_VIEW);
        hookNotificationCornerClass(module, loader, NOTIFICATION_CONTENT_VIEW);
        hookNotificationCornerClass(module, loader, NOTIFICATION_GROUP_COLLAPSE_CONTAINER);
        hookNotificationCornerClass(module, loader, LANDSCAPE_HEADS_UP_NOTIFICATION_VIEW);
        hookNotificationCornerClass(module, loader, MEDIA_CAROUSE_TRANSITION_LAYOUT);
    }

    private static void hookNotificationCornerClass(
            FlymeStatusBarSizer module, ClassLoader loader, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
                constructor.setAccessible(true);
                module.intercept(constructor, chain -> {
                    Object result = chain.proceed();
                    Object target = chain.getThisObject();
                    if (target instanceof View) {
                        View view = (View) target;
                        view.post(() -> applyNotificationCardCornerRadius(view, className));
                    }
                    return result;
                });
            }
            try {
                Method method = clazz.getDeclaredMethod(
                        "onConfigurationChanged",
                        Configuration.class);
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Object result = chain.proceed();
                    Object target = chain.getThisObject();
                    if (target instanceof View) {
                        applyNotificationCardCornerRadius((View) target, className);
                    }
                    return result;
                });
            } catch (NoSuchMethodException ignored) {
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification corner radius for " + className,
                    t);
        }
    }

    private static void applyNotificationCardCornerRadius(View view, String className) {
        if (view == null) {
            return;
        }
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        if (!config.notificationCardCornerRadiusEnabled) {
            return;
        }
        int radiusPx = notificationCornerRadiusPx(view.getContext(), config);
        if (ACTIVATABLE_NOTIFICATION_VIEW.equals(className)) {
            FlymeStatusBarSizer.setFieldCompat(view, "mClipCornerRadius", radiusPx);
            Object roundableState = FlymeStatusBarSizer.invokeMethodCompat(
                    view,
                    "getRoundableState",
                    new Class<?>[0]);
            FlymeStatusBarSizer.invokeMethodCompat(
                    roundableState,
                    "setMaxRadius",
                    new Class<?>[]{float.class},
                    (float) radiusPx);
            FlymeStatusBarSizer.invokeMethodCompat(
                    view,
                    "applyRoundnessAndInvalidate",
                    new Class<?>[0]);
            FlymeStatusBarSizer.invokeMethodCompat(view, "setBackground", new Class<?>[0]);
            applyNotificationOutline(view, radiusPx);
        } else if (NOTIFICATION_CONTENT_VIEW.equals(className)) {
            FlymeStatusBarSizer.setFieldCompat(view, "mCustomRemoteViewRadius", radiusPx);
        } else if (NOTIFICATION_GROUP_COLLAPSE_CONTAINER.equals(className)) {
            FlymeStatusBarSizer.setFieldCompat(view, "mClipCornerRadius", radiusPx);
            FlymeStatusBarSizer.invokeMethodCompat(view, "setBackground", new Class<?>[0]);
            applyNotificationOutline(view, radiusPx);
        } else if (LANDSCAPE_HEADS_UP_NOTIFICATION_VIEW.equals(className)) {
            FlymeStatusBarSizer.setFieldCompat(view, "mClipCornerRadius", (float) radiusPx);
            FlymeStatusBarSizer.invokeMethodCompat(view, "setBackground", new Class<?>[0]);
            applyNotificationOutline(view, radiusPx);
        } else if (MEDIA_CAROUSE_TRANSITION_LAYOUT.equals(className)) {
            applyNotificationOutline(view, radiusPx);
        }
        view.invalidateOutline();
        view.invalidate();
    }

    private static void applyNotificationOutline(View view, int radiusPx) {
        view.setClipToOutline(true);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View outlineView, Outline outline) {
                outline.setRoundRect(0, 0, outlineView.getWidth(), outlineView.getHeight(),
                        radiusPx);
            }
        });
    }

    private static int notificationCornerRadiusPx(
            Context context, FlymeStatusBarSizer.NotificationConfigSnapshot config) {
        return Math.round(config.notificationCardCornerRadiusDp
                * context.getResources().getDisplayMetrics().density);
    }

    private static void hookNotificationSystemBlurOnly(
            FlymeStatusBarSizer module, ClassLoader loader) {
        hookActivatableNotificationPushBg(module, loader);
        hookMzBackgroundBlur(module, loader);
        hookWallpaperBackgroundBlur(module, loader);
        hookMediaSystemBlurOnly(module, loader);
        hookMediaControlPanelAsyncBitmap(module, loader);
        hookMediaPlayerTextColor(module, loader);
        hookMediaSeekBarProgressTint(module, loader);
    }

    private static void hookActivatableNotificationPushBg(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(ACTIVATABLE_NOTIFICATION_VIEW, false, loader);
            Method setBackground = clazz.getDeclaredMethod("setBackground");
            Method isSupportBlur = clazz.getDeclaredMethod("isSupportBlur");
            Field pushBackground = clazz.getDeclaredField("mPushNotificationBg");
            setBackground.setAccessible(true);
            isSupportBlur.setAccessible(true);
            pushBackground.setAccessible(true);
            module.intercept(setBackground, chain -> {
                View row = (View) chain.getThisObject();
                Object icon = pushBackground.get(row);
                if (icon == null
                        || !FlymeStatusBarSizer.loadNotificationConfig(row.getContext())
                                .notificationSystemBlurOnlyEnabled
                        || !(Boolean) isSupportBlur.invoke(row)) {
                    return chain.proceed();
                }
                pushBackground.set(row, null);
                try {
                    return chain.proceed();
                } finally {
                    if (pushBackground.get(row) == null) {
                        pushBackground.set(row, icon);
                    }
                }
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook push notification background", t);
        }
    }

    private static void hookMzBackgroundBlur(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.systemui.utils.MzBlurUtils", false, loader);
            Class<?> function0 = Class.forName("kotlin.jvm.functions.Function0", false, loader);
            Method method = clazz.getDeclaredMethod(
                    "setBackgroundBlurDrawable",
                    View.class,
                    int.class,
                    float.class,
                    float.class,
                    int.class,
                    boolean.class,
                    int.class,
                    int.class,
                    function0,
                    java.util.function.Consumer.class);
            hookMediaBlurColor(module, method, 4);
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook media live blur", t);
        }
    }

    private static void hookWallpaperBackgroundBlur(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.wallpaper.WallpaperBlurDrawableManager", false, loader);
            hookMediaBlurColor(module, clazz.getDeclaredMethod(
                    "setAllForegroundColor", View.class, int.class), 1);
            hookMediaBlurColor(module, clazz.getDeclaredMethod(
                    "addBlurDrawableTo",
                    View.class, int.class, float.class, float.class, float.class, float.class), 1);
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook media wallpaper blur", t);
        }
    }

    private static void hookMediaBlurColor(
            FlymeStatusBarSizer module, Method method, int colorArgIndex) {
        method.setAccessible(true);
        module.intercept(method, chain -> {
            View view = (View) chain.getArg(0);
            if (!isMediaNotificationRoot(view)) {
                return chain.proceed();
            }
            var config = FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
            if (!config.notificationSystemBlurOnlyEnabled) {
                return chain.proceed();
            }
            int color = resolveNotificationSystemBlurOnlyColor(view, config);
            if (color == (Integer) chain.getArg(colorArgIndex)) {
                return chain.proceed();
            }
            Object[] args = chain.getArgs().toArray();
            args[colorArgIndex] = color;
            return chain.proceed(args);
        });
    }

    private static void hookMediaSystemBlurOnly(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(MEDIA_CAROUSE_TRANSITION_LAYOUT, false, loader);
            Method setMediaBackground = clazz.getDeclaredMethod("setMediaBackground", BitmapDrawable.class);
            setMediaBackground.setAccessible(true);
            module.intercept(setMediaBackground, chain -> {
                View player = (View) chain.getThisObject();
                if (chain.getArg(0) != null && FlymeStatusBarSizer.loadNotificationConfig(
                        player.getContext()).notificationSystemBlurOnlyEnabled) {
                    return chain.proceed(new Object[]{null});
                }
                return chain.proceed();
            });

            Method setBackground = clazz.getDeclaredMethod("setBackground");
            setBackground.setAccessible(true);
            module.intercept(setBackground, chain -> {
                Object result = chain.proceed();
                View player = (View) chain.getThisObject();
                var config = FlymeStatusBarSizer.loadNotificationConfig(player.getContext());
                applyNotificationTextFollowStatusBar(player, config.notificationTextFollowStatusBarEnabled);
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook notification media blur", t);
        }
    }

    private static void hookMediaControlPanelAsyncBitmap(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> panelClass = Class.forName(MEDIA_CONTROL_PANEL, false, loader);
            Class<?> holderClass = Class.forName(MEDIA_VIEW_HOLDER, false, loader);
            Field context = panelClass.getField("mContext");
            Field holderField = panelClass.getField("mMediaViewHolder");
            Field mergedArt = panelClass.getField("mMergedArtWork");
            Field maskColor = panelClass.getField("mCalulatedViewMaskColor");
            Field notifyAgain = panelClass.getField("mNotifyWhenFinishedForAsyncLoadBitmapAgain");
            Field needsRefresh = panelClass.getField("mNeedRefreshMergedArtWork");
            Method getPlayer = holderClass.getMethod("getPlayer");
            Method getMediaMaskBg = holderClass.getMethod("getMediaMaskBg");
            Method getViewMask = holderClass.getMethod("getViewMask");
            Method setMaskVisibility = panelClass.getMethod("setMaskVisibility", boolean.class);
            Method asyncLoad = panelClass.getMethod("asyncLoadBitmap", boolean.class);
            Method finishLoad = panelClass.getMethod(
                    "lambda$asyncLoadBitmap$30",
                    BitmapDrawable.class, Integer.class, boolean.class, boolean[].class);

            module.intercept(finishLoad, chain -> {
                Object panel = chain.getThisObject();
                if (!FlymeStatusBarSizer.loadNotificationConfig((Context) context.get(panel))
                        .notificationSystemBlurOnlyEnabled) {
                    return chain.proceed();
                }
                Object holder = holderField.get(panel);
                if (holder == null || !isMediaNotificationRoot((View) getPlayer.invoke(holder))) {
                    return chain.proceed();
                }
                // Let Flyme finish the request without publishing its background-only bitmap.
                Object result = chain.proceed(new Object[]{null, null, chain.getArg(2), chain.getArg(3)});
                clearMediaArtworkMask(panel, holder, getMediaMaskBg, getViewMask, setMaskVisibility);
                boolean[] dirty = (boolean[]) needsRefresh.get(panel);
                if (dirty != null) {
                    dirty[0] = true;
                }
                return result;
            });

            module.intercept(asyncLoad, chain -> {
                Object panel = chain.getThisObject();
                if (!FlymeStatusBarSizer.loadNotificationConfig((Context) context.get(panel))
                        .notificationSystemBlurOnlyEnabled) {
                    return chain.proceed();
                }
                Object holder = holderField.get(panel);
                if (holder == null || !isMediaNotificationRoot((View) getPlayer.invoke(holder))) {
                    return chain.proceed();
                }
                notifyAgain.setBoolean(panel, (Boolean) chain.getArg(0));
                mergedArt.set(panel, null);
                maskColor.set(panel, null);
                clearMediaArtworkMask(panel, holder, getMediaMaskBg, getViewMask, setMaskVisibility);
                return null;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook media background bitmap", t);
        }
    }

    private static void clearMediaArtworkMask(
            Object panel, Object holder, Method getMediaMaskBg, Method getViewMask,
            Method setMaskVisibility) throws ReflectiveOperationException {
        ImageView artworkMask = (ImageView) getMediaMaskBg.invoke(holder);
        if (artworkMask.getDrawable() != null) {
            artworkMask.setImageDrawable(null);
        }
        View gradientMask = (View) getViewMask.invoke(holder);
        if (gradientMask.getVisibility() != View.GONE) {
            setMaskVisibility.invoke(panel, false);
        }
    }

    private static void hookMediaPlayerTextColor(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(MEDIA_CONTROL_PANEL, false, loader);
            Method method = clazz.getDeclaredMethod("setPlayerTextColor");
            method.setAccessible(true);
            module.intercept(method, chain -> {
                View player = resolveMediaPlayerView(chain.getThisObject());
                if (player != null) {
                    updateNotificationTextColors(player, false, 0);
                }
                Object result = chain.proceed();
                if (player != null) {
                    FlymeStatusBarSizer.NotificationConfigSnapshot config =
                            FlymeStatusBarSizer.loadNotificationConfig(player.getContext());
                    if (isMediaNotificationRoot(player)) {
                        applyNotificationTextFollowStatusBar(
                                player, config.notificationTextFollowStatusBarEnabled);
                    }
                    if (config.notificationTextFollowStatusBarEnabled) {
                        applyMediaNotificationButtonTints(chain.getThisObject(), player);
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification media text color",
                    t);
        }
    }

    private static void hookMediaSeekBarProgressTint(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.media.controls.ui.binder.SeekBarObserver",
                    false,
                    loader);
            Class<?> progressClass = Class.forName(
                    "com.android.systemui.media.controls.ui.viewmodel.SeekBarViewModel$Progress",
                    false,
                    loader);
            Method method;
            try {
                method = clazz.getDeclaredMethod("onChanged", progressClass);
            } catch (NoSuchMethodException e) {
                method = clazz.getDeclaredMethod("onChanged", Object.class);
            }
            method.setAccessible(true);
            module.intercept(method, chain -> {
                Object result = chain.proceed();
                applyMediaSeekBarObserverProgressTint(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification media progress tint",
                    t);
        }
    }

    private static void applyMediaSeekBarObserverProgressTint(Object observer) {
        Object holder = FlymeStatusBarSizer.getFieldCompat(observer, "holder");
        Object view = FlymeStatusBarSizer.invokeNoArgCompat(holder, "getSeekBar");
        if (!(view instanceof SeekBar)) {
            return;
        }
        SeekBar seekBar = (SeekBar) view;
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(seekBar.getContext());
        if (!config.enabled || !config.notificationTextFollowStatusBarEnabled) {
            return;
        }
        Integer textColor = resolveNotificationTextTintColor(seekBar);
        if (textColor != null) {
            applyNotificationMediaProgressTint(seekBar, textColor);
        }
    }

    private static View resolveMediaPlayerView(Object target) {
        Object holder = FlymeStatusBarSizer.getFieldCompat(target, "mMediaViewHolder");
        Object player = FlymeStatusBarSizer.invokeNoArgCompat(holder, "getPlayer");
        return player instanceof View ? (View) player : null;
    }

    private static void applyMediaNotificationButtonTints(Object controller, View player) {
        Integer textColor = resolveNotificationTextTintColor(player);
        if (textColor == null) {
            return;
        }
        Object holder = FlymeStatusBarSizer.getFieldCompat(controller, "mMediaViewHolder");
        applyMediaHolderButtonTint(holder, "getActionPlayPause", textColor);
        applyMediaHolderButtonTint(holder, "getActionNext", textColor);
        applyMediaHolderButtonTint(holder, "getActionPrev", textColor);
        applyMediaHolderButtonTint(holder, "getAction0", textColor);
        applyMediaHolderButtonTint(holder, "getAction1", textColor);
        applyMediaHolderButtonTint(holder, "getAction2", textColor);
        applyMediaHolderButtonTint(holder, "getAction3", textColor);
        applyMediaHolderButtonTint(holder, "getAction4", textColor);
        applyMediaHolderButtonTint(holder, "getPlayButton", textColor);
        applyMediaHolderButtonTint(holder, "getPrevButton", textColor);
        applyMediaHolderButtonTint(holder, "getNextButton", textColor);
        applyMediaHolderProgressTint(holder, textColor);
    }

    private static void applyMediaHolderButtonTint(Object holder, String methodName, int textColor) {
        Object view = FlymeStatusBarSizer.invokeNoArgCompat(holder, methodName);
        if (view instanceof ImageView) {
            applyNotificationMediaButtonTint((ImageView) view, textColor);
        }
    }

    private static void applyMediaHolderProgressTint(Object holder, int textColor) {
        Object view = FlymeStatusBarSizer.invokeNoArgCompat(holder, "getSeekBar");
        if (view instanceof SeekBar) {
            applyNotificationMediaProgressTint((SeekBar) view, textColor);
        }
    }

    private static int resolveNotificationSystemBlurOnlyColor(
            View view, FlymeStatusBarSizer.NotificationConfigSnapshot config) {
        int mode = config.notificationSystemBlurCarrierColorMode;
        if (mode == NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_LIGHT) {
            return config.notificationSystemBlurLightColor;
        }
        if (mode == NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_DARK) {
            return config.notificationSystemBlurDarkColor;
        }
        return isNightMode(view)
                ? config.notificationSystemBlurDarkColor
                : config.notificationSystemBlurLightColor;
    }

    private static boolean isNightMode(View view) {
        Context context = view == null ? null : view.getContext();
        if (context == null) {
            return false;
        }
        int nightMode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightMode == Configuration.UI_MODE_NIGHT_YES;
    }

    private static void applyUpdatedNotificationTextFollowStatusBar(Object target) {
        if (!(target instanceof View)) {
            return;
        }
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(((View) target).getContext());
        if (!config.enabled
                || !config.notificationSystemBlurOnlyEnabled
                || !config.notificationTextFollowStatusBarEnabled) {
            return;
        }
        applyNotificationTextFollowStatusBar(target, true);
    }

    private static void applyNotificationTextFollowStatusBar(Object target, boolean enabled) {
        View root = findNotificationTextRoot(target);
        if (root == null) {
            return;
        }
        rememberNotificationTextFollowRoot(root, enabled);
        Integer textColor = enabled ? resolveNotificationTextTintColor(root) : null;
        // Content updates still traverse new children even when the requested color is unchanged.
        updateNotificationTextColors(root, textColor != null, textColor == null ? 0 : textColor);
        if (enabled) {
            synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
                NOTIFICATION_TEXT_FOLLOW_ROOTS.put(root, textColor);
            }
        }
    }

    private static void rememberNotificationTextFollowRoot(View root, boolean enabled) {
        synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
            if (enabled) {
                NOTIFICATION_TEXT_FOLLOW_ROOTS.putIfAbsent(root, null);
            } else {
                NOTIFICATION_TEXT_FOLLOW_ROOTS.remove(root);
            }
        }
    }

    private static void scheduleNotificationTextFollowStatusBarRefresh(Object anchor) {
        synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
            if (notificationTextFollowRefreshScheduled) {
                return;
            }
            notificationTextFollowRefreshScheduled = true;
        }
        // Coalesce receiver/expansion callbacks; never walk notification trees inside them.
        NOTIFICATION_TEXT_HANDLER.post(NOTIFICATION_TEXT_REFRESH);
    }

    private static void refreshNotificationTextFollowStatusBar() {
        ArrayList<View> roots;
        synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
            roots = new ArrayList<>(NOTIFICATION_TEXT_FOLLOW_ROOTS.keySet());
        }
        for (View root : roots) {
            if (root == null || !root.isAttachedToWindow()) {
                rememberNotificationTextFollowRoot(root, false);
                continue;
            }
            FlymeStatusBarSizer.NotificationConfigSnapshot config =
                    FlymeStatusBarSizer.loadNotificationConfig(root.getContext());
            if (!config.enabled || !config.notificationTextFollowStatusBarEnabled) {
                updateNotificationTextColors(root, false, 0);
                rememberNotificationTextFollowRoot(root, false);
                continue;
            }
            Integer textColor = resolveNotificationTextTintColor(root);
            synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
                Integer previous = NOTIFICATION_TEXT_FOLLOW_ROOTS.get(root);
                if (textColor != null && textColor.equals(previous)) continue;
            }
            updateNotificationTextColors(root, textColor != null, textColor == null ? 0 : textColor);
            synchronized (NOTIFICATION_TEXT_FOLLOW_ROOTS) {
                NOTIFICATION_TEXT_FOLLOW_ROOTS.put(root, textColor);
            }
        }
        refreshNotificationTextFollowViews();
    }

    private static void refreshNotificationTextFollowViews() {
        ArrayList<TextView> views;
        synchronized (NOTIFICATION_TEXT_FOLLOW_VIEWS) {
            views = new ArrayList<>(NOTIFICATION_TEXT_FOLLOW_VIEWS.keySet());
        }
        for (TextView view : views) {
            if (view == null || !view.isAttachedToWindow()) {
                rememberNotificationTextFollowView(view, false);
                continue;
            }
            applyNotificationTextViewTintIfNeeded(view);
        }
    }

    private static Integer resolveNotificationTextTintColor(View root) {
        if (shouldUseKeyguardNotificationTextColor(root)
                && Color.alpha(LAST_KEYGUARD_STATUS_BAR_ICON_TINT) != 0) {
            return LAST_KEYGUARD_STATUS_BAR_ICON_TINT;
        }
        if (Color.alpha(LAST_STATUS_BAR_ICON_TINT) != 0) {
            return LAST_STATUS_BAR_ICON_TINT;
        }
        Integer textColor = FlymeStatusBarSizer.resolveStatusBarIconTintColorCompat(root);
        return textColor;
    }

    private static boolean shouldUseKeyguardNotificationTextColor(View root) {
        return !isHeadsUpNotificationView(root)
                && (LAST_STATUS_BAR_STATE != 0
                || LAST_NOTIFICATION_SHADE_EXPANDED);
    }

    private static boolean isHeadsUpNotificationView(View view) {
        View current = view;
        int depth = 0;
        while (current != null && depth < 10) {
            String className = current.getClass().getName();
            if (className.contains("HeadsUp")
                    || className.contains("LandscapeHeadsUpNotificationView")) {
                return true;
            }
            if (className.contains("ExpandableNotificationRow")
                    && (isTrueMethod(current, "isHeadsUp")
                    || isTrueMethod(current, "isPinned")
                    || isTrueMethod(current, "isHeadsUpState"))) {
                return true;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
            depth++;
        }
        return false;
    }

    private static boolean isTrueMethod(Object target, String name) {
        Object value = FlymeStatusBarSizer.invokeNoArgCompat(target, name);
        return value instanceof Boolean && (Boolean) value;
    }

    private static boolean rememberStatusBarIconTint(Object dispatcher) {
        Object value = FlymeStatusBarSizer.getFieldCompat(dispatcher, "mIconTint");
        if (value instanceof Integer && Color.alpha((Integer) value) != 0) {
            return rememberStatusBarIconTint((Integer) value);
        }
        return false;
    }

    private static boolean rememberStatusBarIconTint(int tint) {
        if (Color.alpha(tint) == 0 || LAST_STATUS_BAR_ICON_TINT == tint) {
            return false;
        }
        LAST_STATUS_BAR_ICON_TINT = tint;
        return true;
    }

    private static boolean rememberKeyguardStatusBarIconTint(int tint) {
        if (Color.alpha(tint) == 0 || LAST_KEYGUARD_STATUS_BAR_ICON_TINT == tint) {
            return false;
        }
        LAST_KEYGUARD_STATUS_BAR_ICON_TINT = tint;
        return true;
    }

    private static boolean rememberKeyguardStatusBarViewTint(Object target) {
        Object clock = FlymeStatusBarSizer.getFieldCompat(target, "mClock");
        if (clock instanceof TextView) {
            return rememberKeyguardStatusBarIconTint(((TextView) clock).getCurrentTextColor());
        }
        return false;
    }

    private static boolean rememberStatusBarViewTint(Object target) {
        if (target instanceof TextView) {
            return rememberStatusBarIconTint(((TextView) target).getCurrentTextColor());
        }
        if (target instanceof ImageView) {
            ColorStateList tintList = ((ImageView) target).getImageTintList();
            if (tintList != null) {
                return rememberStatusBarIconTint(tintList.getDefaultColor());
            }
        }
        return false;
    }

    private static boolean rememberStatusBarClockTextTint(TextView view) {
        if (!"com.android.systemui.statusbar.policy.Clock".equals(view.getClass().getName())) {
            return false;
        }
        String idName = FlymeStatusBarSizer.getSystemUiIdNameCompat(view);
        if ("keyguard_clock".equals(idName) || isInsideKeyguardStatusBar(view)) {
            return rememberKeyguardStatusBarIconTint(view.getCurrentTextColor());
        }
        return "clock".equals(idName) && rememberStatusBarViewTint(view);
    }

    private static boolean isInsideKeyguardStatusBar(View view) {
        ViewParent parent = view.getParent();
        int depth = 0;
        while (parent instanceof View && depth < 8) {
            String className = ((View) parent).getClass().getName();
            if ("com.android.systemui.statusbar.phone.KeyguardStatusBarView".equals(className)
                    || "com.flyme.statusbar.bouncer.KeyguardBouncerStatusBarView".equals(className)) {
                return true;
            }
            parent = ((View) parent).getParent();
            depth++;
        }
        return false;
    }

    private static void applyLiveNotificationControllerTextTint(Object controller) {
        Object display = FlymeStatusBarSizer.getFieldCompat(controller, "mLiveNotificationDisplay");
        if (!(display instanceof View)
                || !shouldLiveNotificationTextFollowStatusBar((View) display)) {
            return;
        }
        Integer textColor = null;
        Object systemColor = FlymeStatusBarSizer.getFieldCompat(controller, "mSystemColor");
        if (systemColor instanceof Integer && Color.alpha((Integer) systemColor) != 0) {
            textColor = (Integer) systemColor;
        }
        if (textColor == null) {
            textColor = resolveNotificationTextTintColor((View) display);
        }
        if (textColor == null) {
            return;
        }
        Object displayInfo = FlymeStatusBarSizer.getFieldCompat(controller, "mDisplayNotificationInfo");
        Object shadeInfo = FlymeStatusBarSizer.getFieldCompat(controller, "mShadeNotificationInfo");
        applyLiveNotificationInfoTextTint(displayInfo, textColor);
        applyLiveNotificationInfoTextTint(shadeInfo, textColor);
        refreshLiveNotificationView(display, displayInfo);
        refreshLiveNotificationView(
                FlymeStatusBarSizer.getFieldCompat(controller, "mLiveNotificationShade"),
                shadeInfo);
    }

    private static boolean shouldLiveNotificationTextFollowStatusBar(View view) {
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        return config.enabled && config.notificationTextFollowStatusBarEnabled;
    }

    private static void applyLiveNotificationInfoTextTint(Object info, int textColor) {
        if (info == null) {
            return;
        }
        FlymeStatusBarSizer.invokeMethodCompat(
                info,
                "setProgressContentColor",
                new Class<?>[]{int.class},
                textColor);
    }

    private static void refreshLiveNotificationView(Object view, Object info) {
        if (view == null || info == null) {
            return;
        }
        FlymeStatusBarSizer.invokeMethodCompat(
                view,
                "setLiveNotificationInfo",
                new Class<?>[]{info.getClass(), boolean.class},
                info,
                false);
    }

    private static void applyLandscapeHeadsUpNotificationTextTint(View view) {
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        boolean enabled = config.enabled && config.notificationTextFollowStatusBarEnabled;
        rememberNotificationTextFollowRoot(view, enabled);
        if (!enabled) {
            updateNotificationTextColors(view, false, 0);
            return;
        }
        Integer textColor = resolveNotificationTextTintColor(view);
        if (textColor != null) {
            updateNotificationTextColors(view, true, textColor);
        }
    }

    private static void applyNotificationTextViewTintIfNeeded(TextView view) {
        if (view == null || isNotificationTextApplyGuardActive(view)) {
            return;
        }
        boolean enabled = shouldFollowStatusBarTintTextView(view);
        rememberNotificationTextFollowView(view, enabled);
        if (!enabled) {
            return;
        }
        Integer textColor = resolveNotificationTextTintColor(view);
        if (textColor != null) {
            applyNotificationTextColor(view, textColor);
        }
    }

    private static void rememberNotificationTextFollowView(TextView view, boolean enabled) {
        synchronized (NOTIFICATION_TEXT_FOLLOW_VIEWS) {
            if (enabled) {
                NOTIFICATION_TEXT_FOLLOW_VIEWS.put(view, Boolean.TRUE);
            } else {
                NOTIFICATION_TEXT_FOLLOW_VIEWS.remove(view);
            }
        }
    }

    private static boolean shouldFollowStatusBarTintTextView(TextView view) {
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        if (!config.enabled || !config.notificationTextFollowStatusBarEnabled) {
            return false;
        }
        return isNotificationPopupTextView(view);
    }

    private static boolean isNotificationPopupTextView(TextView view) {
        String idName = getViewIdName(view);
        if (idName.contains("headsup")
                || idName.contains("heads_up")
                || idName.contains("live_notification")
                || idName.contains("notification_title")
                || idName.contains("notification_content")) {
            return true;
        }
        ViewParent parent = view.getParent();
        int depth = 0;
        while (parent instanceof View && depth < 10) {
            View parentView = (View) parent;
            String className = parentView.getClass().getName();
            if (className.contains("HeadsUp")
                    || className.contains("LandscapeHeadsUpNotificationView")
                    || className.contains("LiveNotificationView")
                    || className.contains("ExpandableNotificationRow")
                    || className.contains("NotificationContentView")) {
                return true;
            }
            parent = parentView.getParent();
            depth++;
        }
        return false;
    }

    private static String getViewIdName(View view) {
        if (view == null || view.getId() == View.NO_ID) {
            return "";
        }
        try {
            return view.getResources().getResourceEntryName(view.getId());
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean isNotificationTextApplyGuardActive(TextView view) {
        synchronized (NOTIFICATION_TEXT_APPLY_GUARDS) {
            return Boolean.TRUE.equals(NOTIFICATION_TEXT_APPLY_GUARDS.get(view));
        }
    }

    private static View findNotificationTextRoot(Object target) {
        if (!(target instanceof View)) {
            return null;
        }
        View view = (View) target;
        if (isMediaNotificationRoot(view)) {
            return view;
        }
        String viewClassName = view.getClass().getName();
        if (viewClassName.contains("ExpandableNotificationRow")
                || viewClassName.contains("NotificationContentView")) {
            return view;
        }
        View fallback = null;
        ViewParent parent = view.getParent();
        int depth = 0;
        while (parent instanceof View && depth < 8) {
            View parentView = (View) parent;
            if (fallback == null) {
                fallback = parentView;
            }
            String className = parentView.getClass().getName();
            if (className.contains("ExpandableNotificationRow")
                    || className.contains("NotificationContentView")) {
                return parentView;
            }
            if (className.contains("NotificationStackScrollLayout")) {
                break;
            }
            parent = parentView.getParent();
            depth++;
        }
        return fallback;
    }

    private static boolean isMediaNotificationRoot(View view) {
        return view != null && MEDIA_CAROUSE_TRANSITION_LAYOUT.equals(view.getClass().getName());
    }

    private static void updateNotificationTextColors(View view, boolean enabled, int textColor) {
        if (view instanceof TextView) {
            if (enabled) {
                applyNotificationTextColor((TextView) view, textColor);
            } else {
                restoreNotificationTextColor((TextView) view);
            }
        } else if (view instanceof ImageView && isMediaNotificationControlButton(view)) {
            if (enabled) {
                applyNotificationMediaButtonTint((ImageView) view, textColor);
            }
        } else if (view instanceof SeekBar && isMediaNotificationProgressBar(view)) {
            if (enabled) {
                applyNotificationMediaProgressTint((SeekBar) view, textColor);
            }
        }
        if (!(view instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            updateNotificationTextColors(group.getChildAt(i), enabled, textColor);
        }
    }

    private static boolean isMediaNotificationControlButton(View view) {
        if (!isInsideMediaNotificationRoot(view)) {
            return false;
        }
        String idName = getViewIdName(view);
        return "actionPlayPause".equals(idName)
                || "actionNext".equals(idName)
                || "actionPrev".equals(idName)
                || "action0".equals(idName)
                || "action1".equals(idName)
                || "action2".equals(idName)
                || "action3".equals(idName)
                || "action4".equals(idName)
                || "playOrpauseButton".equals(idName)
                || "PrevButton".equals(idName)
                || "NextButton".equals(idName);
    }

    private static boolean isMediaNotificationProgressBar(View view) {
        return isInsideMediaNotificationRoot(view)
                && "media_progress_bar".equals(getViewIdName(view));
    }

    private static boolean isInsideMediaNotificationRoot(View view) {
        View current = view;
        int depth = 0;
        while (current != null && depth < 12) {
            if (isMediaNotificationRoot(current)) {
                return true;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
            depth++;
        }
        return false;
    }

    private static void applyNotificationTextColor(TextView view, int textColor) {
        ColorStateList originalColors = NOTIFICATION_TEXT_COLOR_STATES.get(view);
        if (originalColors == null) {
            originalColors = view.getTextColors();
            NOTIFICATION_TEXT_COLOR_STATES.put(view, originalColors);
        }
        int originalColor = originalColors.getColorForState(
                view.getDrawableState(),
                originalColors.getDefaultColor());
        int targetColor = Color.argb(
                Color.alpha(originalColor),
                Color.red(textColor),
                Color.green(textColor),
                Color.blue(textColor));
        if (view.getCurrentTextColor() != targetColor) {
            setNotificationTextColorGuarded(view, targetColor);
        }
    }

    private static void restoreNotificationTextColor(TextView view) {
        ColorStateList originalColors = NOTIFICATION_TEXT_COLOR_STATES.remove(view);
        if (originalColors != null) {
            setNotificationTextColorGuarded(view, originalColors);
        }
    }

    private static void setNotificationTextColorGuarded(TextView view, int color) {
        synchronized (NOTIFICATION_TEXT_APPLY_GUARDS) {
            NOTIFICATION_TEXT_APPLY_GUARDS.put(view, Boolean.TRUE);
        }
        try {
            view.setTextColor(color);
        } finally {
            synchronized (NOTIFICATION_TEXT_APPLY_GUARDS) {
                NOTIFICATION_TEXT_APPLY_GUARDS.remove(view);
            }
        }
    }

    private static void setNotificationTextColorGuarded(TextView view, ColorStateList colors) {
        synchronized (NOTIFICATION_TEXT_APPLY_GUARDS) {
            NOTIFICATION_TEXT_APPLY_GUARDS.put(view, Boolean.TRUE);
        }
        try {
            view.setTextColor(colors);
        } finally {
            synchronized (NOTIFICATION_TEXT_APPLY_GUARDS) {
                NOTIFICATION_TEXT_APPLY_GUARDS.remove(view);
            }
        }
    }

    private static void applyNotificationMediaButtonTint(ImageView view, int textColor) {
        ColorStateList tint = view.getImageTintList();
        if (tint == null || tint.getDefaultColor() != textColor) {
            view.setImageTintList(ColorStateList.valueOf(textColor));
        }
        view.setColorFilter(textColor, PorterDuff.Mode.SRC_IN);
    }

    private static void applyNotificationMediaProgressTint(SeekBar view, int textColor) {
        ColorStateList tint = ColorStateList.valueOf(textColor);
        if (view.getProgressTintList() == null
                || view.getProgressTintList().getDefaultColor() != textColor) {
            view.setProgressTintList(tint);
        }
        if (view.getThumbTintList() == null
                || view.getThumbTintList().getDefaultColor() != textColor) {
            view.setThumbTintList(tint);
        }
        Drawable progress = view.getProgressDrawable();
        if (progress instanceof LayerDrawable) {
            Drawable layer = ((LayerDrawable) progress).findDrawableByLayerId(android.R.id.progress);
            if (layer != null) {
                layer.setTint(textColor);
            }
        } else if (progress != null) {
            progress.setTint(textColor);
        }
        Drawable thumb = view.getThumb();
        if (thumb != null) {
            thumb.setTint(textColor);
        }
    }

    private static void hookNotificationIconTint(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.StatusBarIconView",
                    false,
                    loader);
            Method updateIconColor = clazz.getDeclaredMethod("updateIconColor");
            updateIconColor.setAccessible(true);
            module.intercept(updateIconColor, chain -> {
                Object result = chain.proceed();
                clearNotificationAppIconTintIfNeeded(chain.getThisObject());
                if (rememberStatusBarViewTint(chain.getThisObject())) {
                    scheduleNotificationTextFollowStatusBarRefresh(chain.getThisObject());
                }
                return result;
            });

            Method onDarkChanged = clazz.getDeclaredMethod(
                    "onDarkChanged",
                    ArrayList.class,
                    float.class,
                    int.class);
            onDarkChanged.setAccessible(true);
            module.intercept(onDarkChanged, chain -> {
                Object result = chain.proceed();
                clearNotificationAppIconTintIfNeeded(chain.getThisObject());
                if (rememberStatusBarViewTint(chain.getThisObject())) {
                    scheduleNotificationTextFollowStatusBarRefresh(chain.getThisObject());
                } else {
                    Object tint = chain.getArg(2);
                    if (tint instanceof Integer && rememberStatusBarIconTint((Integer) tint)) {
                        scheduleNotificationTextFollowStatusBarRefresh(chain.getThisObject());
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning("Failed to hook notification icon tint", t);
        }
    }

    private static void hookNotificationStatusBarIconUpdate(
            FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.StatusBarIconView",
                    false,
                    loader);
            for (Method method : clazz.getDeclaredMethods()) {
                String name = method.getName();
                if ("updateDrawable".equals(name)) {
                    method.setAccessible(true);
                    module.intercept(method, chain -> {
                        Object result = chain.proceed();
                        applyNotificationStatusBarIconDrawable(chain.getThisObject());
                        return result;
                    });
                    continue;
                }
                if ("onConfigurationChanged".equals(name)
                        && method.getParameterTypes().length == 1
                        && Configuration.class.equals(method.getParameterTypes()[0])) {
                    method.setAccessible(true);
                    module.intercept(method, chain -> {
                        Object result = chain.proceed();
                        Object target = chain.getThisObject();
                        if (target instanceof View) {
                            refreshNotificationAppIconAfterConfigurationChange(
                                    (View) target,
                                    chain.getArg(0) instanceof Configuration
                                            ? (Configuration) chain.getArg(0) : null);
                        }
                        return result;
                    });
                }
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logNotificationWarning(
                    "Failed to hook notification status bar update",
                    t);
        }
    }

    private static void scheduleNotificationAppIconTintClear(ImageView view) {
        if (!isNotificationAppIconTintClearCandidate(view)) {
            return;
        }
        synchronized (NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED) {
            if (Boolean.TRUE.equals(NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED.get(view))) {
                return;
            }
            NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED.put(view, Boolean.TRUE);
        }
        Runnable clearRunnable = () -> {
            try {
                clearNotificationAppIconTintIfNeeded(view);
            } finally {
                synchronized (NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED) {
                    NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED.remove(view);
                }
            }
        };
        boolean posted;
        try {
            posted = view.post(clearRunnable);
        } catch (Throwable ignored) {
            posted = false;
        }
        if (posted) {
            return;
        }
        synchronized (NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED) {
            NOTIFICATION_APP_ICON_TINT_CLEAR_SCHEDULED.remove(view);
        }
        clearNotificationAppIconTintIfNeeded(view);
    }

    private static boolean shouldKeepNotificationAppIconOriginalColors(ImageView view) {
        if (view == null) {
            return false;
        }
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        if (!config.enabled || !config.notificationAppIconEnabled) {
            return false;
        }
        return isNotificationAppIconApplied(
                view,
                resolveNotificationViewNotification(view));
    }

    private static NotificationAppIconBinding resolveNotificationAppIconBinding(View view) {
        if (view == null || !isNotificationBackedStatusBarIconView(view)) {
            return null;
        }
        Object value = FlymeStatusBarSizer.invokeNoArgCompat(view, "getNotification");
        if (!(value instanceof StatusBarNotification)) {
            return null;
        }
        return resolveNotificationAppIconBinding(view, (StatusBarNotification) value);
    }

    private static NotificationAppIconBinding resolveNotificationAppIconBinding(
            View view, StatusBarNotification sbn) {
        if (view == null || sbn == null) {
            return null;
        }
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        if (!config.enabled || !config.notificationAppIconEnabled) {
            return null;
        }
        String packageName = resolveNotificationSourcePackage(sbn);
        if (TextUtils.isEmpty(packageName)) {
            return null;
        }
        int userId = resolveNotificationUserId(sbn);
        if (!shouldUseApplicationIconForNotification(view.getContext(), packageName, userId)) {
            return null;
        }
        int renderSizePx = resolveNotificationAppIconRenderSize(view);
        if (renderSizePx <= 0) {
            return null;
        }
        int paddingPx = dp(view, config.notificationAppIconPaddingDp);
        int nightMode = readNightModeMask(view.getResources().getConfiguration());
        // Which artwork is used is part of the identity. Without it a toggle would keep hitting the
        // cached drawable produced by the previous mode, so the icon would not change until a restart.
        int iconSource = resolveNotificationIconSource(config, packageName);
        NotificationAppIconViewSignature signature = new NotificationAppIconViewSignature(
                packageName,
                userId,
                renderSizePx,
                paddingPx,
                nightMode,
                iconSource);
        return new NotificationAppIconBinding(
                sbn.getNotification(),
                packageName,
                userId,
                signature);
    }

    private static RenderedNotificationAppIcon resolveNotificationStatusBarIconDrawable(
            View view, NotificationAppIconBinding binding) {
        if (view == null || binding == null) {
            return null;
        }
        RenderedNotificationAppIcon cachedIcon = getRenderedNotificationAppIconDrawable(view, binding.signature);
        if (cachedIcon != null) {
            return cachedIcon;
        }
        RenderedNotificationAppIcon anipIcon = resolveAnipNotificationAppIconDrawable(view, binding);
        if (anipIcon != null) {
            cacheRenderedNotificationAppIcon(binding.signature, anipIcon);
            return anipIcon;
        }
        Drawable drawable = getCachedNotificationApplicationIcon(
                view.getContext(),
                binding.packageName,
                binding.userId);
        if (drawable == null) {
            return null;
        }
        RenderedNotificationAppIcon renderedIcon = createNotificationStatusBarIconDrawable(
                view,
                drawable,
                binding.signature.renderSizePx,
                ICON_SOURCE_APPLICATION);
        if (renderedIcon == null) {
            return null;
        }
        cacheRenderedNotificationAppIcon(binding.signature, renderedIcon);
        return renderedIcon;
    }

    private static String resolveNotificationSourcePackage(StatusBarNotification sbn) {
        Object value = FlymeStatusBarSizer.invokeNoArgCompat(sbn, "getOrigPackageName");
        if (value instanceof String && !TextUtils.isEmpty((String) value)) {
            return (String) value;
        }
        String packageName = sbn == null ? null : sbn.getPackageName();
        return TextUtils.isEmpty(packageName) ? null : packageName;
    }

    private static ApplicationInfo resolveNotificationApplicationInfo(
            Context context, String packageName, int userId) {
        if (context == null || TextUtils.isEmpty(packageName)) {
            return null;
        }
        PackageManager packageManager = context.getPackageManager();
        if (packageManager == null) {
            return null;
        }
        if (userId >= 0) {
            Object value = FlymeStatusBarSizer.invokeMethodCompat(
                    packageManager,
                    "getApplicationInfoAsUser",
                    new Class<?>[]{String.class, int.class, int.class},
                    packageName,
                    0,
                    userId);
            if (value instanceof ApplicationInfo) {
                return (ApplicationInfo) value;
            }
        }
        try {
            return packageManager.getApplicationInfo(packageName, 0);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int resolveNotificationUserId(StatusBarNotification sbn) {
        Object userIdValue = FlymeStatusBarSizer.invokeNoArgCompat(sbn, "getUserId");
        if (userIdValue instanceof Integer && ((Integer) userIdValue).intValue() >= 0) {
            return ((Integer) userIdValue).intValue();
        }
        Object userHandle = sbn == null ? null : sbn.getUser();
        Object identifier = FlymeStatusBarSizer.invokeNoArgCompat(userHandle, "getIdentifier");
        int userId = identifier instanceof Integer ? ((Integer) identifier).intValue() : -1;
        return Math.max(userId, 0);
    }

    private static boolean shouldUseApplicationIconForNotification(
            Context context, String packageName, int userId) {
        if (context == null || TextUtils.isEmpty(packageName)) {
            return false;
        }
        String cacheKey = buildNotificationAppIconEligibilityCacheKey(packageName, userId);
        synchronized (NOTIFICATION_APP_ICON_ELIGIBILITY_CACHE) {
            Boolean cached = NOTIFICATION_APP_ICON_ELIGIBILITY_CACHE.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }
        ApplicationInfo appInfo = resolveNotificationApplicationInfo(context, packageName, userId);
        boolean shouldReplace = shouldUseApplicationIconForNotification(
                context,
                packageName,
                appInfo);
        synchronized (NOTIFICATION_APP_ICON_ELIGIBILITY_CACHE) {
            NOTIFICATION_APP_ICON_ELIGIBILITY_CACHE.put(cacheKey, shouldReplace);
        }
        return shouldReplace;
    }

    private static String buildNotificationAppIconEligibilityCacheKey(
            String packageName, int userId) {
        return packageName + ":" + userId;
    }

    private static boolean shouldUseApplicationIconForNotification(
            Context context, String packageName, ApplicationInfo appInfo) {
        if (context == null || appInfo == null || TextUtils.isEmpty(packageName)) {
            return false;
        }
        if (isCoreSystemNotificationPackage(packageName)) {
            return false;
        }
        int flags = appInfo.flags;
        boolean isSystemApp = (flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        boolean isUpdatedSystemApp = (flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
        if (!isSystemApp && !isUpdatedSystemApp) {
            return true;
        }
        return hasLauncherEntry(context.getPackageManager(), packageName);
    }

    private static boolean isCoreSystemNotificationPackage(String packageName) {
        return PACKAGE_ANDROID.equals(packageName)
                || SYSTEM_UI.equals(packageName);
    }

    /** Artwork drawn from the ANIP bundle. */
    private static final int ICON_SOURCE_ANIP = 0;
    /** Artwork drawn from the application's own (desktop) icon. */
    private static final int ICON_SOURCE_APPLICATION = 1;

    /**
     * Which artwork the current settings select for {@code packageName}.
     *
     * <p>Part of the rendered-icon identity so that flipping either switch takes effect on the icons
     * already on screen instead of waiting for the next SystemUI restart.
     */
    private static int resolveNotificationIconSource(
            FlymeStatusBarSizer.NotificationConfigSnapshot config, String packageName) {
        if (config == null) {
            return ICON_SOURCE_APPLICATION;
        }
        return isAnipIconModeAllowed(config, packageName)
                ? ICON_SOURCE_ANIP
                : ICON_SOURCE_APPLICATION;
    }

    private static boolean hasLauncherEntry(PackageManager packageManager, String packageName) {
        if (packageManager == null || TextUtils.isEmpty(packageName)) {
            return false;
        }
        try {
            return packageManager.getLaunchIntentForPackage(packageName) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Builds the status bar icon from the bundled ANIP artwork, or returns {@code null} so the caller
     * falls back to the application's own (desktop) icon.
     *
     * <p>The decoded bitmap goes through {@link #createNotificationStatusBarIconDrawable} so ANIP icons
     * receive the same padding and sizing as the desktop-icon path. Their source is retained so the
     * binding step preserves system tint even when a later view reuses the rendered bitmap.
     */
    private static RenderedNotificationAppIcon resolveAnipNotificationAppIconDrawable(
            View view, NotificationAppIconBinding binding) {
        if (view == null || binding == null) {
            return null;
        }
        try {
            FlymeStatusBarSizer.NotificationConfigSnapshot config =
                    FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
            if (!isAnipIconModeAllowed(config, binding.packageName)) {
                logAnipProbe(binding.packageName, "blocked by mode", config);
                return null;
            }
            AnipIconLibrary library = AnipIconLibrary.get();
            Context context = view.getContext();
            // The bundle is not shipped in the APK, so the catalog only exists after a download. Each
            // process reads its own copy; a process that cannot see one simply leaves the desktop icon.
            java.io.File bundleDirectory = resolveAnipBundleDirectory(context);
            if (bundleDirectory == null) {
                logAnipProbe(binding.packageName, "no local bundle", config);
                return null;
            }
            if (!library.load(bundleDirectory)) {
                logAnipProbe(binding.packageName, "library load failed", config);
                return null;
            }
            AnipIconRule rule = library.find(binding.packageName);
            if (rule == null) {
                logAnipProbe(binding.packageName, "no rule in bundle", config);
                return null;
            }
            Bitmap bitmap = library.loadBitmap(bundleDirectory, rule);
            if (bitmap == null || bitmap.isRecycled()) {
                logAnipProbe(binding.packageName, "bitmap decode failed", config);
                return null;
            }
            BitmapDrawable bitmapDrawable = new BitmapDrawable(view.getResources(), bitmap);
            clearDrawableColorState(bitmapDrawable);
            RenderedNotificationAppIcon renderedIcon = createNotificationStatusBarIconDrawable(
                    view, bitmapDrawable, binding.signature.renderSizePx, ICON_SOURCE_ANIP);
            if (renderedIcon == null) {
                logAnipProbe(binding.packageName, "render returned null", config);
                return null;
            }
            // Deliberately not recoloured here. The artwork is a monochrome silhouette, which is
            // exactly what the status bar tints itself: StatusBarIconView runs updateIconColor for its
            // own icons, and this module already hooks the tint dispatcher. Painting the colour here
            // would fight that and pin one colour into the cached drawable.
            return renderedIcon;
        } catch (Throwable t) {
            logAnipProbe(binding.packageName, "threw " + t, null);
            return null;
        }
    }

    /**
     * Diagnostic trace of the ANIP decision for one package.
     *
     * <p>Guarded by its own flag so it can be switched off without touching the feature itself, and
     * throttled per package to keep a busy status bar from flooding the log.
     */
    private static void logAnipProbe(String packageName, String stage,
            FlymeStatusBarSizer.NotificationConfigSnapshot config) {
        if (!ANIP_PROBE_ENABLED) {
            return;
        }
        long now = android.os.SystemClock.elapsedRealtime();
        synchronized (ANIP_PROBE_LOCK) {
            Long last = ANIP_PROBE_LAST.get(packageName);
            if (last != null && now - last.longValue() < ANIP_PROBE_INTERVAL_MS) {
                return;
            }
            ANIP_PROBE_LAST.put(packageName, Long.valueOf(now));
        }
        String detail = config == null
                ? "config=null"
                : "enabled=" + config.enabled
                        + ",appIcon=" + config.notificationAppIconEnabled
                        + ",anip=" + config.anipIconEnabled
                        + ",mode=" + config.anipIconMode;
        FlymeStatusBarSizer.logNotificationWarning(
                "ANIP probe " + packageName + " -> " + stage + " [" + detail + "]", null);
    }

    /**
     * Resolves this process's downloaded bundle while reconciling the settings app's target.
     *
     * <p>Looked up once per process: the check touches the filesystem and this runs on the notification
     * icon update path. {@link #clearRenderedNotificationAppIconCache()} runs on every configuration
     * change and resets it, so a bundle installed while the module is loaded is picked up after the
     * settings app triggers a refresh.
     */
    private static java.io.File resolveAnipBundleDirectory(Context context) {
        if (context == null) {
            return null;
        }
        syncAnipBundle(context, true);
        if (AnipBundleSync.isRemoved(ModuleConfig.getRemotePreferences())) return null;
        synchronized (ANIP_BUNDLE_LOCK) {
            if (ANIP_BUNDLE_RESOLVED) {
                return ANIP_BUNDLE_DIRECTORY;
            }
        }
        java.io.File directory = null;
        try {
            AnipBundleStore.Installed installed = AnipBundleStore.resolve(context);
            if (installed != null) {
                // Verify readability rather than trusting the metadata: access differs per process.
                java.io.File manifest = new java.io.File(installed.directory, "manifest.json");
                if (manifest.isFile() && manifest.canRead()) {
                    directory = installed.directory;
                }
            }
        } catch (Throwable ignored) {
            directory = null;
        }
        synchronized (ANIP_BUNDLE_LOCK) {
            ANIP_BUNDLE_DIRECTORY = directory;
            ANIP_BUNDLE_RESOLVED = true;
        }
        return directory;
    }

    /**
     * Rebuilds the notification icons this module painted, after the status bar icon colour changed.
     *
     * <p>Monochrome ANIP artwork is recoloured with that colour, so the result is only correct for the
     * scene it was produced in. The rendered-icon cache is keyed by colour, which means a re-resolve is
     * needed to notice the change; without this the previous colour stays baked into the cached
     * drawable for as long as the notification lives.
     *
     * @param iconTint the colour that will now be used.
     */
    public static void refreshTrackedNotificationIconsForTintChange(int iconTint) {
        if (!beginNotificationIconRefresh(iconTint)) {
            return;
        }
        refreshTrackedNotificationIcons();
    }

    /**
     * Rebuilds the tracked notification icons unconditionally.
     *
     * <p>Used when settings changed: the artwork for a package can switch between ANIP and the desktop
     * icon, and the tint comparison in {@link #refreshTrackedNotificationIconsForTintChange(int)} would
     * short-circuit that because the colour itself did not move. Without this, turning either switch off
     * leaves the previous artwork on screen until SystemUI restarts.
     */
    public static void forceRefreshTrackedNotificationIcons() {
        refreshTrackedNotificationIconsForTintChange(Integer.MIN_VALUE);
    }

    /**
     * Records the tint that the icons are about to be rebuilt for.
     *
     * @return whether a rebuild is actually needed; false when nothing changed since the last call.
     */
    private static boolean beginNotificationIconRefresh(int iconTint) {
        if (iconTint != Integer.MIN_VALUE) {
            if (lastNotifiedIconTint == iconTint) {
                return false;
            }
            lastNotifiedIconTint = iconTint;
        }
        return true;
    }

    /** Drops the colour/artwork cache and re-resolves every tracked notification icon. */
    private static void refreshTrackedNotificationIcons() {
        java.util.ArrayList<View> views = new java.util.ArrayList<>();
        synchronized (ANIP_TRACKED_ICON_VIEWS) {
            java.util.Iterator<View> iterator = ANIP_TRACKED_ICON_VIEWS.iterator();
            while (iterator.hasNext()) {
                View view = iterator.next();
                if (view == null) {
                    iterator.remove();
                    continue;
                }
                views.add(view);
            }
        }
        if (views.isEmpty()) {
            return;
        }
        // Cached drawables carry the artwork that was current when they were produced.
        clearRenderedNotificationAppIconCache();
        for (View view : views) {
            try {
                applyNotificationStatusBarIconDrawable(view);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Whether ANIP artwork may be used for {@code packageName}.
     *
     * <p>The persisted override map is decoded through a small process-wide cache because this runs
     * on every notification icon update, and re-parsing the JSON each time would be wasteful.
     */
    private static boolean isAnipIconModeAllowed(
            FlymeStatusBarSizer.NotificationConfigSnapshot config, String packageName) {
        if (config == null || !config.enabled || !config.anipIconEnabled) {
            return false;
        }
        if (AnipBundleSync.isRemoved(ModuleConfig.getRemotePreferences())) return false;
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        String raw = config.anipIconMode;
        if (raw == null) {
            raw = SettingsStore.DEFAULT_ANIP_ICON_MODE;
        }
        Map<String, Integer> overrides;
        synchronized (ANIP_OVERRIDE_CACHE_LOCK) {
            if (raw.equals(ANIP_OVERRIDE_CACHE_SOURCE)) {
                overrides = ANIP_OVERRIDE_CACHE;
            } else {
                overrides = AnipIconMode.decodeOverrides(raw);
                ANIP_OVERRIDE_CACHE_SOURCE = raw;
                ANIP_OVERRIDE_CACHE = overrides;
            }
        }
        Integer override = overrides.get(packageName);
        int mode = override != null ? override.intValue() : AnipIconMode.FOLLOW;
        return mode != AnipIconMode.APPLICATION;
    }

    private static Drawable getCachedNotificationApplicationIcon(
            Context context, String packageName, int userId) {
        if (context == null || TextUtils.isEmpty(packageName)) {
            return null;
        }
        try {
            Method method = flymeGetApplicationIconMethod;
            if (method == null) {
                Class<?> clazz = Class.forName(
                        FLYME_STATUS_BAR_ICON_UTILS,
                        false,
                        context.getClassLoader());
                method = clazz.getDeclaredMethod(
                        "getApplicationIcon",
                        Context.class,
                        String.class,
                        int.class);
                method.setAccessible(true);
                flymeGetApplicationIconMethod = method;
            }
            Object value = method.invoke(null, context, packageName, userId);
            return value instanceof Drawable ? (Drawable) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Drawable cloneNotificationIconDrawable(Drawable drawable) {
        if (drawable == null) {
            return null;
        }
        try {
            Drawable.ConstantState state = drawable.getConstantState();
            if (state != null) {
                Drawable clone = state.newDrawable().mutate();
                clone.setLevel(drawable.getLevel());
                clearDrawableColorState(clone);
                return clone;
            }
            Drawable mutated = drawable.mutate();
            clearDrawableColorState(mutated);
            return mutated;
        } catch (Throwable ignored) {
            clearDrawableColorState(drawable);
            return drawable;
        }
    }

    private static int resolveNotificationAppIconRenderSize(View view) {
        if (view == null) {
            return 0;
        }
        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        if (config.enabled && config.notificationAppIconEnabled) {
            return dp(view, config.notificationAppIconSizeDp);
        }
        int sizePx = Math.max(view.getWidth(), view.getHeight());
        if (sizePx > 0) {
            return sizePx;
        }
        sizePx = Math.max(view.getMeasuredWidth(), view.getMeasuredHeight());
        if (sizePx > 0) {
            return sizePx;
        }
        ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        if (layoutParams != null) {
            sizePx = Math.max(layoutParams.width, layoutParams.height);
            if (sizePx > 0) {
                return sizePx;
            }
        }
        return dp(view, DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP);
    }

    private static RenderedNotificationAppIcon createNotificationStatusBarIconDrawable(
            View view,
            Drawable drawable,
            int sizePx,
            int iconSource) {
        Drawable working = cloneNotificationIconDrawable(drawable);
        if (view == null || working == null) {
            return new RenderedNotificationAppIcon(working, null, iconSource);
        }
        if (sizePx <= 0) {
            return new RenderedNotificationAppIcon(working, null, iconSource);
        }
        Bitmap bitmap = createFittedNotificationAppIconBitmap(view, working, sizePx);
        if (bitmap == null) {
            return new RenderedNotificationAppIcon(working, null, iconSource);
        }
        BitmapDrawable bitmapDrawable = new BitmapDrawable(view.getResources(), bitmap);
        clearDrawableColorState(bitmapDrawable);
        return new RenderedNotificationAppIcon(bitmapDrawable, bitmap, iconSource);
    }

    private static RenderedNotificationAppIcon getRenderedNotificationAppIconDrawable(
            View view, NotificationAppIconViewSignature signature) {
        if (view == null || signature == null) {
            return null;
        }
        CachedNotificationAppIcon cachedIcon;
        synchronized (RENDERED_NOTIFICATION_APP_ICON_CACHE) {
            cachedIcon = RENDERED_NOTIFICATION_APP_ICON_CACHE.get(signature);
            if (cachedIcon != null && cachedIcon.bitmap.isRecycled()) {
                RENDERED_NOTIFICATION_APP_ICON_CACHE.remove(signature);
                cachedIcon = null;
            }
        }
        if (cachedIcon == null) {
            return null;
        }
        BitmapDrawable drawable = new BitmapDrawable(view.getResources(), cachedIcon.bitmap);
        clearDrawableColorState(drawable);
        return new RenderedNotificationAppIcon(drawable, cachedIcon.bitmap, cachedIcon.iconSource);
    }

    private static void cacheRenderedNotificationAppIcon(
            NotificationAppIconViewSignature signature, RenderedNotificationAppIcon renderedIcon) {
        if (signature == null || renderedIcon == null
                || renderedIcon.bitmap == null || renderedIcon.bitmap.isRecycled()) {
            return;
        }
        synchronized (RENDERED_NOTIFICATION_APP_ICON_CACHE) {
            RENDERED_NOTIFICATION_APP_ICON_CACHE.put(signature,
                    new CachedNotificationAppIcon(renderedIcon.bitmap, renderedIcon.iconSource));
        }
    }

    private static Bitmap createFittedNotificationAppIconBitmap(
            View view,
            Drawable drawable,
            int sizePx) {
        if (view == null || drawable == null || sizePx <= 0) {
            return null;
        }
        Bitmap sourceBitmap = createBitmapFromDrawable(drawable, sizePx);
        if (sourceBitmap == null || sourceBitmap.isRecycled()) {
            return null;
        }
        int targetSize = Math.max(1, sizePx);
        Rect sourceBounds = findVisibleBitmapBounds(sourceBitmap);
        if (sourceBounds.isEmpty()) {
            sourceBounds.set(0, 0, sourceBitmap.getWidth(), sourceBitmap.getHeight());
        }
        int insetPx = Math.max(0, dp(view, DEFAULT_NOTIFICATION_APP_ICON_INSET_DP));
        int availableSize = Math.max(1, targetSize - insetPx * 2);
        float scale = Math.min(
                (float) availableSize / Math.max(1, sourceBounds.width()),
                (float) availableSize / Math.max(1, sourceBounds.height()));
        int destWidth = Math.max(1, Math.round(sourceBounds.width() * scale));
        int destHeight = Math.max(1, Math.round(sourceBounds.height() * scale));
        int left = (targetSize - destWidth) / 2;
        int top = (targetSize - destHeight) / 2;
        Bitmap bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        Rect destBounds = new Rect(left, top, left + destWidth, top + destHeight);
        canvas.drawBitmap(sourceBitmap, sourceBounds, destBounds, paint);
        return bitmap;
    }

    private static Rect findVisibleBitmapBounds(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return new Rect();
        }
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int left = width;
        int top = height;
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (Color.alpha(bitmap.getPixel(x, y)) <= 8) {
                    continue;
                }
                if (x < left) {
                    left = x;
                }
                if (x > right) {
                    right = x;
                }
                if (y < top) {
                    top = y;
                }
                if (y > bottom) {
                    bottom = y;
                }
            }
        }
        if (right < left || bottom < top) {
            return new Rect();
        }
        return new Rect(left, top, right + 1, bottom + 1);
    }

    private static boolean restoreNotificationStatusBarIconDrawableIfNeeded(ImageView view) {
        if (view == null || !isNotificationBackedStatusBarIconView(view)) {
            return false;
        }
        Notification notification = resolveNotificationViewNotification(view);
        if (!isNotificationAppIconApplied(view, notification)) {
            return false;
        }
        synchronized (NOTIFICATION_APP_ICON_RESTORE_GUARDS) {
            if (Boolean.TRUE.equals(NOTIFICATION_APP_ICON_RESTORE_GUARDS.get(view))) {
                return false;
            }
            NOTIFICATION_APP_ICON_RESTORE_GUARDS.put(view, Boolean.TRUE);
        }
        try {
            clearNotificationAppIconReplacementState(view, notification);
            FlymeStatusBarSizer.invokeNoArgCompat(view, "updateDrawable");
            restoreNotificationAppIconTintState(view);
            return true;
        } catch (Throwable ignored) {
            setNotificationAppIconActive(view, true);
            markNotificationAppIconReplacement(notification, true);
            return false;
        } finally {
            synchronized (NOTIFICATION_APP_ICON_RESTORE_GUARDS) {
                NOTIFICATION_APP_ICON_RESTORE_GUARDS.remove(view);
            }
        }
    }

    private static void applyNotificationStatusBarIconViewStyle(ImageView view) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        FlymeStatusBarSizer.rememberOriginalLayoutCompat(view, lp);
        FlymeStatusBarSizer.rememberOriginalNotificationIconPaddingCompat(view);

        FlymeStatusBarSizer.NotificationConfigSnapshot config =
                FlymeStatusBarSizer.loadNotificationConfig(view.getContext());
        boolean customize = shouldCustomizeNotificationStatusBarIconView(view, config);
        boolean changed = false;

        int[] originalSize = FlymeStatusBarSizer.getOriginalSizeCompat(view);
        if (customize) {
            int targetWidth = dp(view, config.notificationAppIconSizeDp);
            if (targetWidth > 0 && lp.width != targetWidth) {
                lp.width = targetWidth;
                changed = true;
            }
            if (originalSize != null && lp.height != originalSize[1]) {
                lp.height = originalSize[1];
                changed = true;
            }
        } else if (originalSize != null) {
            if (lp.width != originalSize[0]) {
                lp.width = originalSize[0];
                changed = true;
            }
            if (lp.height != originalSize[1]) {
                lp.height = originalSize[1];
                changed = true;
            }
        }

        int[] originalPadding = FlymeStatusBarSizer.getOriginalPaddingCompat(view);
        if (originalPadding != null) {
            int left = originalPadding[0];
            int top = originalPadding[1];
            int right = originalPadding[2];
            int bottom = originalPadding[3];
            if (customize) {
                int padding = dp(view, config.notificationAppIconPaddingDp);
                left = padding;
                top = padding;
                right = padding;
                bottom = padding;
            }
            int[] currentPadding = FlymeStatusBarSizer.readViewPaddingDirectCompat(view);
            if (currentPadding[0] != left || currentPadding[1] != top
                    || currentPadding[2] != right || currentPadding[3] != bottom) {
                view.setPadding(left, top, right, bottom);
                changed = true;
            }
        }

        if (changed) {
            view.setLayoutParams(lp);
            view.requestLayout();
            view.invalidate();
        }
    }

    private static boolean shouldCustomizeNotificationStatusBarIconView(
            ImageView view, FlymeStatusBarSizer.NotificationConfigSnapshot config) {
        if (view == null
                || config == null
                || !config.enabled
                || !config.notificationAppIconEnabled) {
            return false;
        }
        return isNotificationBackedStatusBarIconView(view);
    }

    private static Bitmap createBitmapFromDrawable(Drawable drawable, int sizePx) {
        if (drawable == null || sizePx <= 0) {
            return null;
        }
        if (drawable instanceof BitmapDrawable) {
            Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
            if (bitmap != null && !bitmap.isRecycled()) {
                return bitmap;
            }
        }
        Drawable working = drawable;
        try {
            Drawable.ConstantState constantState = drawable.getConstantState();
            if (constantState != null) {
                working = constantState.newDrawable().mutate();
            } else {
                working = drawable.mutate();
            }
        } catch (Throwable ignored) {
            working = drawable;
        }
        clearDrawableColorState(working);
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        working.setBounds(0, 0, sizePx, sizePx);
        working.draw(canvas);
        return bitmap;
    }

    private static void clearDrawableColorState(Drawable drawable) {
        if (drawable == null) {
            return;
        }
        try {
            drawable.setTintList((ColorStateList) null);
        } catch (Throwable ignored) {
        }
        try {
            drawable.setColorFilter((ColorFilter) null);
        } catch (Throwable ignored) {
        }
    }

    private static void markNotificationAppIconReplacement(Notification notification, boolean replaced) {
        if (notification == null || notification.extras == null) {
            return;
        }
        try {
            if (replaced) {
                notification.extras.putBoolean(EXTRA_NOTIFICATION_APP_ICON_REPLACED, true);
                return;
            }
            notification.extras.remove(EXTRA_NOTIFICATION_APP_ICON_REPLACED);
        } catch (Throwable ignored) {
        }
    }

    private static boolean wasNotificationAppIconReplaced(Notification notification) {
        return notification != null
                && notification.extras != null
                && notification.extras.getBoolean(EXTRA_NOTIFICATION_APP_ICON_REPLACED, false);
    }

    private static Notification resolveNotificationViewNotification(View view) {
        if (view == null) {
            return null;
        }
        Object value = FlymeStatusBarSizer.invokeNoArgCompat(view, "getNotification");
        if (!(value instanceof StatusBarNotification)) {
            return null;
        }
        return ((StatusBarNotification) value).getNotification();
    }

    private static boolean isNotificationAppIconApplied(View view, Notification notification) {
        return isNotificationAppIconActive(view)
                || wasNotificationAppIconReplaced(notification);
    }

    private static boolean isNotificationAppIconTintClearCandidate(ImageView view) {
        if (view == null || !isNotificationAppIconActive(view)) {
            return false;
        }
        // ANIP artwork is a monochrome silhouette, so it must keep whatever tint the status bar
        // applies. Only the desktop-icon path needs the tint cleared, because those icons carry their
        // own colours.
        synchronized (ANIP_TRACKED_ICON_VIEWS) {
            return !ANIP_TRACKED_ICON_VIEWS.contains(view);
        }
    }

    private static boolean isNotificationAppIconActive(View view) {
        synchronized (NOTIFICATION_APP_ICON_ACTIVE_STATES) {
            return Boolean.TRUE.equals(NOTIFICATION_APP_ICON_ACTIVE_STATES.get(view));
        }
    }

    private static void setNotificationAppIconActive(View view, boolean active) {
        if (view == null) {
            return;
        }
        synchronized (NOTIFICATION_APP_ICON_ACTIVE_STATES) {
            if (active) {
                NOTIFICATION_APP_ICON_ACTIVE_STATES.put(view, Boolean.TRUE);
            } else {
                NOTIFICATION_APP_ICON_ACTIVE_STATES.remove(view);
            }
        }
    }

    private static void clearNotificationAppIconReplacementState(
            View view, Notification notification) {
        setNotificationAppIconActive(view, false);
        clearNotificationAppIconRenderState(view);
        markNotificationAppIconReplacement(notification, false);
        synchronized (ANIP_TRACKED_ICON_VIEWS) {
            ANIP_TRACKED_ICON_VIEWS.remove(view);
        }
    }

    private static void rememberNotificationAppIconTintState(ImageView view) {
        if (view == null) {
            return;
        }
        ColorStateList tintList = view.getImageTintList();
        ColorFilter colorFilter = view.getColorFilter();
        synchronized (NOTIFICATION_APP_ICON_TINT_STATES) {
            if (tintList == null
                    && colorFilter == null
                    && NOTIFICATION_APP_ICON_TINT_STATES.containsKey(view)) {
                return;
            }
            NOTIFICATION_APP_ICON_TINT_STATES.put(
                    view,
                    new NotificationAppIconTintState(tintList, colorFilter));
        }
    }

    private static void restoreNotificationAppIconTintState(ImageView view) {
        restoreNotificationAppIconTintState(view, false);
    }

    private static void restoreNotificationAppIconTintState(ImageView view, boolean refreshColor) {
        if (view == null) {
            return;
        }
        NotificationAppIconTintState tintState;
        synchronized (NOTIFICATION_APP_ICON_TINT_STATES) {
            tintState = NOTIFICATION_APP_ICON_TINT_STATES.remove(view);
        }
        if (tintState == null
                || (tintState.tintList == null && tintState.colorFilter == null)) {
            FlymeStatusBarSizer.invokeNoArgCompat(view, "updateIconColor");
            return;
        }
        try {
            view.setImageTintList(tintState.tintList);
        } catch (Throwable ignored) {
        }
        try {
            view.setColorFilter(tintState.colorFilter);
        } catch (Throwable ignored) {
        }
        if (refreshColor) {
            FlymeStatusBarSizer.invokeNoArgCompat(view, "updateIconColor");
        }
    }

    /** All render paths must bind the actual source before a tint hook can observe the new icon. */
    private static void applyRenderedNotificationAppIcon(
            ImageView view, RenderedNotificationAppIcon renderedIcon) {
        setNotificationAppIconActive(view, true);
        boolean isAnip = renderedIcon.iconSource == ICON_SOURCE_ANIP;
        synchronized (ANIP_TRACKED_ICON_VIEWS) {
            if (isAnip) {
                ANIP_TRACKED_ICON_VIEWS.add(view);
            } else {
                ANIP_TRACKED_ICON_VIEWS.remove(view);
            }
        }
        clearDrawableColorState(renderedIcon.drawable);
        view.setImageDrawable(renderedIcon.drawable);
        if (isAnip) {
            // A previous desktop icon may have cleared both tint channels. Restore the tint list
            // and ask SystemUI to apply its current colour rather than retaining an old filter.
            restoreNotificationAppIconTintState(view, true);
        } else {
            clearNotificationAppIconTintIfNeeded(view);
            scheduleNotificationAppIconTintClear(view);
        }
    }

    private static RenderedNotificationAppIcon getReusableNotificationAppIcon(
            ImageView view, NotificationAppIconViewSignature signature) {
        if (view == null || signature == null || !isNotificationAppIconActive(view)) {
            return null;
        }
        synchronized (NOTIFICATION_APP_ICON_LAST_SIGNATURES) {
            NotificationAppIconViewSignature lastSignature =
                    NOTIFICATION_APP_ICON_LAST_SIGNATURES.get(view);
            return signature.equals(lastSignature)
                    ? NOTIFICATION_APP_ICON_LAST_RENDERED_ICONS.get(view) : null;
        }
    }

    private static void rememberNotificationAppIconRenderState(
            View view, NotificationAppIconViewSignature signature, RenderedNotificationAppIcon renderedIcon) {
        if (view == null || signature == null || renderedIcon == null || renderedIcon.drawable == null) {
            return;
        }
        synchronized (NOTIFICATION_APP_ICON_LAST_SIGNATURES) {
            NOTIFICATION_APP_ICON_LAST_SIGNATURES.put(view, signature);
            NOTIFICATION_APP_ICON_LAST_RENDERED_ICONS.put(view, renderedIcon);
        }
    }

    private static void clearNotificationAppIconRenderState(View view) {
        if (view == null) {
            return;
        }
        synchronized (NOTIFICATION_APP_ICON_LAST_SIGNATURES) {
            NOTIFICATION_APP_ICON_LAST_SIGNATURES.remove(view);
            NOTIFICATION_APP_ICON_LAST_RENDERED_ICONS.remove(view);
        }
    }

    private static void refreshNotificationAppIconAfterConfigurationChange(
            View view, Configuration configuration) {
        if (!(view instanceof ImageView) || !isNotificationBackedStatusBarIconView(view)) {
            return;
        }
        int nightMode = readNightModeMask(configuration);
        if (nightMode != -1 && nightMode != LAST_NOTIFICATION_APP_ICON_VIEW_REFRESH_NIGHT) {
            LAST_NOTIFICATION_APP_ICON_VIEW_REFRESH_NIGHT = nightMode;
            clearFlymeNotificationAppIconCache(view.getContext());
            clearRenderedNotificationAppIconCache();
        }
        view.post(() -> applyNotificationStatusBarIconDrawable(view));
    }

    private static void clearFlymeNotificationAppIconCache(Context context) {
        if (context == null) {
            return;
        }
        try {
            Method method = flymeClearApplicationIconCacheMethod;
            if (method == null) {
                Class<?> clazz = Class.forName(
                        FLYME_STATUS_BAR_ICON_UTILS,
                        false,
                        context.getClassLoader());
                method = clazz.getDeclaredMethod("clearAppCache");
                method.setAccessible(true);
                flymeClearApplicationIconCacheMethod = method;
            }
            method.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    private static int readNightModeMask(Configuration configuration) {
        if (configuration == null) {
            return -1;
        }
        return configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK;
    }

    private static boolean isNotificationBackedStatusBarIconView(View view) {
        if (view == null) {
            return false;
        }
        if (!"com.android.systemui.statusbar.StatusBarIconView".equals(view.getClass().getName())) {
            return false;
        }
        return FlymeStatusBarSizer.invokeNoArgCompat(view, "getNotification") != null;
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static final class NotificationAppIconBinding {
        final Notification notification;
        final String packageName;
        final int userId;
        final NotificationAppIconViewSignature signature;

        NotificationAppIconBinding(
                Notification notification,
                String packageName,
                int userId,
                NotificationAppIconViewSignature signature) {
            this.notification = notification;
            this.packageName = packageName;
            this.userId = userId;
            this.signature = signature;
        }
    }

    private static final class NotificationAppIconViewSignature {
        final String packageName;
        final int userId;
        final int renderSizePx;
        final int paddingPx;
        final int nightMode;
        /** Configured source preference; the rendered icon may fall back to application artwork. */
        final int iconSource;

        NotificationAppIconViewSignature(
                String packageName,
                int userId,
                int renderSizePx,
                int paddingPx,
                int nightMode,
                int iconSource) {
            this.packageName = packageName;
            this.userId = userId;
            this.renderSizePx = renderSizePx;
            this.paddingPx = paddingPx;
            this.nightMode = nightMode;
            this.iconSource = iconSource;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof NotificationAppIconViewSignature)) {
                return false;
            }
            NotificationAppIconViewSignature other = (NotificationAppIconViewSignature) obj;
            return userId == other.userId
                    && renderSizePx == other.renderSizePx
                    && paddingPx == other.paddingPx
                    && nightMode == other.nightMode
                    && iconSource == other.iconSource
                    && TextUtils.equals(packageName, other.packageName);
        }

        @Override
        public int hashCode() {
            int result = packageName == null ? 0 : packageName.hashCode();
            result = 31 * result + userId;
            result = 31 * result + renderSizePx;
            result = 31 * result + paddingPx;
            result = 31 * result + nightMode;
            result = 31 * result + iconSource;
            return result;
        }
    }

    private static final class RenderedNotificationAppIcon {
        final Drawable drawable;
        final Bitmap bitmap;
        final int iconSource;

        RenderedNotificationAppIcon(Drawable drawable, Bitmap bitmap, int iconSource) {
            this.drawable = drawable;
            this.bitmap = bitmap;
            this.iconSource = iconSource;
        }
    }

    /** Shared cache entries retain actual provenance but never a view-bound drawable. */
    private static final class CachedNotificationAppIcon {
        final Bitmap bitmap;
        final int iconSource;

        CachedNotificationAppIcon(Bitmap bitmap, int iconSource) {
            this.bitmap = bitmap;
            this.iconSource = iconSource;
        }
    }

    private static final class NotificationAppIconTintState {
        final ColorStateList tintList;
        final ColorFilter colorFilter;

        NotificationAppIconTintState(ColorStateList tintList, ColorFilter colorFilter) {
            this.tintList = tintList;
            this.colorFilter = colorFilter;
        }
    }
}
