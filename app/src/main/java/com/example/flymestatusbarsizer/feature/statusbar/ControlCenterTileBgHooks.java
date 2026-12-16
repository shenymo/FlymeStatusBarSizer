package com.example.flymestatusbarsizer.feature.statusbar;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.MonetColorResolver;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Customizes background color and opacity for Flyme Control Center tiles,
 * large cards (Device Center, Connectivity, Media), square active tiles,
 * circle icon active badges (Wi-Fi/Mobile/Bluetooth/etc.),
 * and brightness/volume slider tracks & progress fills.
 */
public final class ControlCenterTileBgHooks {
    private static final String TAG = "ControlCenterTileBg";
    private static final String QS_TILE_VIEW_IMPL =
            "com.android.systemui.qs.tileimpl.QSTileViewImpl";
    private static final String QS_ICON_VIEW_IMPL =
            "com.android.systemui.qs.tileimpl.QSIconViewImpl";
    private static final String SQUARE_QS_TILE_VIEW_IMPL =
            "com.flyme.systemui.qs.tileimpl.SquareQSTileViewImpl";
    private static final String FLYME_CUSTOM_QS_TILE_VIEW =
            "com.flyme.systemui.qs.tileimpl.FlymeCustomQSTileView";
    private static final String BRIGHTNESS_SLIDER_VIEW =
            "com.android.systemui.settings.brightness.BrightnessSliderView";
    private static final String TOGGLE_SEEK_BAR =
            "com.android.systemui.settings.brightness.ToggleSeekBar";
    private static final String MZ_QS_PANEL =
            "com.flyme.systemui.controlcenter.phone.MzQSPanel";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<View, Boolean> QS_TILE_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> CUSTOM_TILE_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, CircleIconState> CIRCLE_ICON_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> SLIDER_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> QS_PANELS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final class CircleIconState {
        final String spec;
        final int state;

        CircleIconState(String spec, int state) {
            this.spec = spec;
            this.state = state;
        }
    }

    private ControlCenterTileBgHooks() {
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        installQsTileViewImpl(module, loader);
        installQsIconViewImpl(module, loader);
        installFlymeCustomQsTileView(module, loader);
        installBrightnessSliderView(module, loader);
        installToggleSeekBar(module, loader);
        installMzQsPanel(module, loader);
    }

    private static void installQsTileViewImpl(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> tileClass = Class.forName(QS_TILE_VIEW_IMPL, false, loader);
            Method getBg = tileClass.getDeclaredMethod("getBackgroundColorForState", int.class, boolean.class);
            getBg.setAccessible(true);
            module.intercept(getBg, chain -> {
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    View view = (View) target;
                    QS_TILE_VIEWS.put(view, Boolean.TRUE);
                    Context context = view.getContext();
                    FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
                    ModuleConfig config = ModuleConfig.load(context);
                    if (config.enabled && config.controlCenterTileBgEnabled) {
                        int state = chain.getArg(0) instanceof Integer ? (Integer) chain.getArg(0) : 1;
                        boolean disabled = chain.getArg(1) instanceof Boolean && (Boolean) chain.getArg(1);
                        boolean night = isNightMode(context);
                        boolean isSquareActive = state == 2 && !disabled
                                && SQUARE_QS_TILE_VIEW_IMPL.equals(view.getClass().getName());
                        if (isSquareActive) {
                            boolean brightnessRelative = isBrightnessRelativeTile(view);
                            if (isDefaultActiveColor(config, night, brightnessRelative)) {
                                Object nativeResult = chain.proceed();
                                if (nativeResult instanceof Integer) {
                                    return applyActiveOpacity((Integer) nativeResult, config, night);
                                }
                                return nativeResult;
                            }
                            return resolveActiveColor(context, config, night, brightnessRelative);
                        }
                        if (state == 0 || state == 1 || state == 2) {
                            return resolveRegularColor(context, config, night);
                        }
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable error) {
            Log.w(TAG, "QSTileViewImpl hook unavailable", error);
        }
    }

    private static void installQsIconViewImpl(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> iconClass = Class.forName(QS_ICON_VIEW_IMPL, false, loader);

            Method getCircleBgColor = iconClass.getDeclaredMethod("getCircleIconBgColor", String.class, int.class);
            getCircleBgColor.setAccessible(true);
            module.intercept(getCircleBgColor, chain -> {
                Object nativeResult = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    View view = (View) target;
                    String spec = chain.getArg(0) instanceof String ? (String) chain.getArg(0) : null;
                    int state = chain.getArg(1) instanceof Integer ? (Integer) chain.getArg(1) : 1;
                    CIRCLE_ICON_VIEWS.put(view, new CircleIconState(spec, state));
                    if (state == 2 && nativeResult instanceof Integer && ((Integer) nativeResult) != 0) {
                        Context context = view.getContext();
                        FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
                        ModuleConfig config = ModuleConfig.load(context);
                        if (config.enabled && config.controlCenterTileBgEnabled) {
                            boolean night = isNightMode(context);
                            if ("mobile".equals(spec)) {
                                if (isDefaultMobileActiveColor(config, night)) {
                                    return applyActiveOpacity((Integer) nativeResult, config, night);
                                }
                                return resolveMobileActiveColor(context, config, night);
                            }
                            if (isDefaultActiveColor(config, night, false)) {
                                return applyActiveOpacity((Integer) nativeResult, config, night);
                            }
                            return resolveActiveColor(context, config, night, false);
                        }
                    }
                }
                return nativeResult;
            });

            try {
                Method setIconForUiModelChange = iconClass.getDeclaredMethod("setIconForUiModelChange");
                setIconForUiModelChange.setAccessible(true);
                module.intercept(setIconForUiModelChange, chain -> {
                    Object result = chain.proceed();
                    Object target = chain.getThisObject();
                    if (target instanceof View) {
                        View view = (View) target;
                        CircleIconState circleState = CIRCLE_ICON_VIEWS.get(view);
                        if (circleState != null && circleState.state == 2) {
                            refreshCircleIconView(view, circleState);
                        }
                    }
                    return result;
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }
        } catch (Throwable error) {
            Log.w(TAG, "QSIconViewImpl hook unavailable", error);
        }
    }

    private static void installFlymeCustomQsTileView(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> customClass = Class.forName(FLYME_CUSTOM_QS_TILE_VIEW, false, loader);
            Method getBg = customClass.getDeclaredMethod("getBackgroundColorForState", int.class);
            getBg.setAccessible(true);
            module.intercept(getBg, chain -> {
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    View view = (View) target;
                    CUSTOM_TILE_VIEWS.put(view, Boolean.TRUE);
                    Context context = view.getContext();
                    FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
                    ModuleConfig config = ModuleConfig.load(context);
                    if (config.enabled && config.controlCenterTileBgEnabled) {
                        int state = chain.getArg(0) instanceof Integer ? (Integer) chain.getArg(0) : 1;
                        if (state == 0 || state == 1 || state == 2) {
                            return resolveRegularColor(context, config, isNightMode(context));
                        }
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable error) {
            Log.w(TAG, "FlymeCustomQSTileView hook unavailable", error);
        }
    }

    private static void installBrightnessSliderView(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> sliderClass = Class.forName(BRIGHTNESS_SLIDER_VIEW, false, loader);

            Method initMethod = sliderClass.getDeclaredMethod("initBrightnessViewComponents");
            initMethod.setAccessible(true);
            module.intercept(initMethod, chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    View view = (View) target;
                    SLIDER_VIEWS.put(view, Boolean.TRUE);
                    applySliderTrackColor(view, false);
                    applySliderProgressColor(view, false);
                }
                return result;
            });

            try {
                Method changeBg = sliderClass.getDeclaredMethod("changeSliderBgColor", int.class);
                changeBg.setAccessible(true);
                module.intercept(changeBg, chain -> {
                    Object target = chain.getThisObject();
                    if (target instanceof View) {
                        View view = (View) target;
                        SLIDER_VIEWS.put(view, Boolean.TRUE);
                        Context context = view.getContext();
                        FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
                        ModuleConfig config = ModuleConfig.load(context);
                        if (config.enabled && config.controlCenterTileBgEnabled) {
                            setSliderTrackColor(view, resolveRegularColor(context, config, isNightMode(context)));
                            return null;
                        }
                    }
                    return chain.proceed();
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }

            try {
                Method updateSuperVolume = sliderClass.getDeclaredMethod("updateSuperVolumeState", boolean.class);
                updateSuperVolume.setAccessible(true);
                module.intercept(updateSuperVolume, chain -> {
                    Object result = chain.proceed();
                    Object target = chain.getThisObject();
                    if (target instanceof View) {
                        View view = (View) target;
                        SLIDER_VIEWS.put(view, Boolean.TRUE);
                        applySliderTrackColor(view, false);
                        applySliderProgressColor(view, false);
                    }
                    return result;
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }
        } catch (Throwable error) {
            Log.w(TAG, "BrightnessSliderView hook unavailable", error);
        }
    }

    private static void installToggleSeekBar(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> seekBarClass = Class.forName(TOGGLE_SEEK_BAR, false, loader);

            try {
                Method onAttached = seekBarClass.getDeclaredMethod("onAttachedToWindow");
                onAttached.setAccessible(true);
                module.intercept(onAttached, chain -> {
                    Object result = chain.proceed();
                    applySliderFromSeekBar(chain.getThisObject());
                    return result;
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }

            try {
                Method onConfigChanged = seekBarClass.getDeclaredMethod("onConfigurationChanged", Configuration.class);
                onConfigChanged.setAccessible(true);
                module.intercept(onConfigChanged, chain -> {
                    Object result = chain.proceed();
                    applySliderFromSeekBar(chain.getThisObject());
                    return result;
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }
        } catch (Throwable error) {
            Log.w(TAG, "ToggleSeekBar hook unavailable", error);
        }
    }

    private static void applySliderFromSeekBar(Object target) {
        if (!(target instanceof View)) {
            return;
        }
        View sliderView = findParentBrightnessSliderView((View) target);
        if (sliderView != null) {
            SLIDER_VIEWS.put(sliderView, Boolean.TRUE);
            applySliderTrackColor(sliderView, false);
            applySliderProgressColor(sliderView, false);
        }
    }

    private static View findParentBrightnessSliderView(View view) {
        ViewParent parent = view.getParent();
        for (int depth = 0; parent != null && depth < 6; depth++) {
            if (parent instanceof View && BRIGHTNESS_SLIDER_VIEW.equals(parent.getClass().getName())) {
                return (View) parent;
            }
            parent = parent.getParent();
        }
        return null;
    }

    private static void installMzQsPanel(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> panelClass = Class.forName(MZ_QS_PANEL, false, loader);

            Method getColor = panelClass.getDeclaredMethod("getColor", boolean.class, String.class);
            getColor.setAccessible(true);
            module.intercept(getColor, chain -> {
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    View view = (View) target;
                    QS_PANELS.put(view, Boolean.TRUE);
                    Context context = view.getContext();
                    FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
                    ModuleConfig config = ModuleConfig.load(context);
                    if (config.enabled && config.controlCenterTileBgEnabled) {
                        boolean night = chain.getArg(0) instanceof Boolean && (Boolean) chain.getArg(0);
                        String key = chain.getArg(1) instanceof String ? (String) chain.getArg(1) : "";
                        if ("brightness_background".equals(key)
                                || "connectivityWrapper".equals(key)
                                || "media_wrapper".equals(key)) {
                            return resolveRegularColor(context, config, night);
                        }
                    }
                }
                return chain.proceed();
            });

            try {
                Method setWrapper = panelClass.getDeclaredMethod(
                        "setWrapperForUiModel", int.class, int.class, int.class, int.class, int.class);
                setWrapper.setAccessible(true);
                module.intercept(setWrapper, chain -> {
                    Object target = chain.getThisObject();
                    if (target instanceof View) {
                        QS_PANELS.put((View) target, Boolean.TRUE);
                    }
                    return chain.proceed();
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }
        } catch (Throwable error) {
            Log.w(TAG, "MzQSPanel hook unavailable", error);
        }
    }

    public static void refresh() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(ControlCenterTileBgHooks::refreshOnMainThread);
            return;
        }
        refreshOnMainThread();
    }

    private static void refreshOnMainThread() {
        ArrayList<View> tiles;
        synchronized (QS_TILE_VIEWS) {
            tiles = new ArrayList<>(QS_TILE_VIEWS.keySet());
        }
        for (View tile : tiles) {
            if (tile != null) {
                try {
                    ReflectUtils.invokeNoArg(tile, "updateResources");
                } catch (Throwable error) {
                    Log.w(TAG, "Failed to refresh QSTileViewImpl", error);
                }
            }
        }

        ArrayList<View> customTiles;
        synchronized (CUSTOM_TILE_VIEWS) {
            customTiles = new ArrayList<>(CUSTOM_TILE_VIEWS.keySet());
        }
        for (View tile : customTiles) {
            if (tile != null) {
                try {
                    ReflectUtils.invokeNoArg(tile, "updateResources");
                } catch (Throwable error) {
                    Log.w(TAG, "Failed to refresh FlymeCustomQSTileView", error);
                }
            }
        }

        ArrayList<Map.Entry<View, CircleIconState>> circleIcons;
        synchronized (CIRCLE_ICON_VIEWS) {
            circleIcons = new ArrayList<>(CIRCLE_ICON_VIEWS.entrySet());
        }
        for (Map.Entry<View, CircleIconState> entry : circleIcons) {
            View iconView = entry.getKey();
            CircleIconState circleState = entry.getValue();
            if (iconView != null && circleState != null) {
                refreshCircleIconView(iconView, circleState);
            }
        }

        ArrayList<View> sliders;
        synchronized (SLIDER_VIEWS) {
            sliders = new ArrayList<>(SLIDER_VIEWS.keySet());
        }
        for (View slider : sliders) {
            if (slider != null) {
                applySliderTrackColor(slider, true);
                applySliderProgressColor(slider, true);
            }
        }

        ArrayList<View> panels;
        synchronized (QS_PANELS) {
            panels = new ArrayList<>(QS_PANELS.keySet());
        }
        for (View panel : panels) {
            if (panel != null) {
                refreshMzQsPanel(panel);
            }
        }
    }

    private static void applySliderTrackColor(View sliderView, boolean restoreIfDisabled) {
        try {
            Context context = sliderView.getContext();
            FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
            ModuleConfig config = ModuleConfig.load(context);
            boolean night = isNightMode(context);
            if (config.enabled && config.controlCenterTileBgEnabled) {
                setSliderTrackColor(sliderView, resolveRegularColor(context, config, night));
            } else if (restoreIfDisabled) {
                int resId = context.getResources().getIdentifier(
                        night ? "qs_slider_bg_for_night" : "qs_slider_bg",
                        "color", context.getPackageName());
                if (resId != 0) {
                    setSliderTrackColor(sliderView, context.getColor(resId));
                }
            }
        } catch (Throwable error) {
            Log.w(TAG, "Failed to apply slider track color", error);
        }
    }

    private static void setSliderTrackColor(View sliderView, int color) {
        Object seekBar = ReflectUtils.getField(sliderView, "mSlider");
        if (seekBar == null) {
            return;
        }
        Object progressDrawable = ReflectUtils.invokeNoArg(seekBar, "getProgressDrawable");
        if (!(progressDrawable instanceof LayerDrawable)) {
            return;
        }
        Drawable bg = ((LayerDrawable) progressDrawable).findDrawableByLayerId(android.R.id.background);
        if (bg instanceof GradientDrawable) {
            ((GradientDrawable) bg.mutate()).setColor(color);
            sliderView.invalidate();
            if (seekBar instanceof View) {
                ((View) seekBar).invalidate();
            }
        }
    }

    private static void applySliderProgressColor(View sliderView, boolean restoreIfDisabled) {
        try {
            Context context = sliderView.getContext();
            FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
            ModuleConfig config = ModuleConfig.load(context);
            boolean night = isNightMode(context);
            boolean superVolume = ReflectUtils.getBooleanField(sliderView, "mMediaSuperVolumeOn", false);
            if (config.enabled && config.controlCenterTileBgEnabled) {
                int color;
                if (isDefaultActiveColor(config, night, superVolume)) {
                    int nativeColor = resolveNativeSliderProgressColor(context, superVolume);
                    if (nativeColor == 0) {
                        return;
                    }
                    color = applyActiveOpacity(nativeColor, config, night);
                } else {
                    color = resolveActiveColor(context, config, night, superVolume);
                }
                setSliderProgressColor(sliderView, color);
            } else if (restoreIfDisabled) {
                int nativeColor = resolveNativeSliderProgressColor(context, superVolume);
                if (nativeColor != 0) {
                    setSliderProgressColor(sliderView, nativeColor);
                }
            }
        } catch (Throwable error) {
            Log.w(TAG, "Failed to apply slider progress color", error);
        }
    }

    private static int resolveNativeSliderProgressColor(Context context, boolean superVolume) {
        int resId = context.getResources().getIdentifier(
                superVolume ? "qs_icon_bg_active_yellow" : "qs_slider_progress",
                "color", context.getPackageName());
        return resId != 0 ? context.getColor(resId) : 0;
    }

    private static void setSliderProgressColor(View sliderView, int color) {
        Object seekBar = ReflectUtils.getField(sliderView, "mSlider");
        if (seekBar == null) {
            return;
        }
        Object progressDrawable = ReflectUtils.invokeNoArg(seekBar, "getProgressDrawable");
        if (!(progressDrawable instanceof LayerDrawable)) {
            return;
        }
        Drawable progressLayer = ((LayerDrawable) progressDrawable).findDrawableByLayerId(android.R.id.progress);
        Drawable inner = progressLayer;
        if (progressLayer instanceof DrawableWrapper) {
            inner = ((DrawableWrapper) progressLayer).getDrawable();
        }
        if (inner instanceof GradientDrawable) {
            ((GradientDrawable) inner.mutate()).setColor(color);
            sliderView.invalidate();
            if (seekBar instanceof View) {
                ((View) seekBar).invalidate();
            }
        }
    }

    private static void refreshCircleIconView(View iconView, CircleIconState circleState) {
        try {
            Method getColor = iconView.getClass().getMethod("getCircleIconBgColor", String.class, int.class);
            Object colorObj = getColor.invoke(iconView, circleState.spec, circleState.state);
            if (!(colorObj instanceof Integer)) {
                return;
            }
            Object drawableObj = ReflectUtils.getField(iconView, "mCircleIconDrawable");
            if (drawableObj instanceof Drawable) {
                ((Drawable) drawableObj).mutate();
            }
            Method setCircleBg = iconView.getClass().getMethod("setCircleIconBg", int.class);
            setCircleBg.invoke(iconView, (Integer) colorObj);
            iconView.invalidate();
        } catch (Throwable error) {
            Log.w(TAG, "Failed to refresh QSIconViewImpl circle bg", error);
        }
    }

    private static void refreshMzQsPanel(View panel) {
        try {
            Context context = panel.getContext();
            ModuleConfig config = ModuleConfig.load(context);
            boolean night = isNightMode(context);
            if (!config.enabled || !config.controlCenterTileBgEnabled) {
                return;
            }
            int regularColor = resolveRegularColor(context, config, night);
            Object connWrapper = ReflectUtils.getField(panel, "mConnectivityTilesWrapper");
            if (connWrapper instanceof View) {
                Drawable bg = ((View) connWrapper).getBackground();
                if (bg != null) {
                    bg.mutate().setTint(regularColor);
                    ((View) connWrapper).invalidate();
                }
            }
            Object bSlider = ReflectUtils.getField(panel, "mBrightnessView");
            if (bSlider instanceof View) {
                SLIDER_VIEWS.put((View) bSlider, Boolean.TRUE);
                setSliderTrackColor((View) bSlider, regularColor);
                applySliderProgressColor((View) bSlider, true);
            }
            Object vSlider = ReflectUtils.getField(panel, "mVolumeView");
            if (vSlider instanceof View) {
                SLIDER_VIEWS.put((View) vSlider, Boolean.TRUE);
                setSliderTrackColor((View) vSlider, regularColor);
                applySliderProgressColor((View) vSlider, true);
            }
        } catch (Throwable error) {
            Log.w(TAG, "Failed to refresh MzQSPanel", error);
        }
    }

    private static boolean isNightMode(Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int resolveRegularColor(Context context, ModuleConfig config, boolean night) {
        int raw = night ? config.controlCenterTileBgDarkColor : config.controlCenterTileBgLightColor;
        int fallback = night
                ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_COLOR
                : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_COLOR;
        int rgb = MonetColorResolver.resolveRgb(context, raw, fallback);
        int opacityPercent = night
                ? config.controlCenterTileBgDarkOpacityPercent
                : config.controlCenterTileBgLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | rgb;
    }

    private static boolean isBrightnessRelativeTile(View tileView) {
        Object specObj = ReflectUtils.invokeNoArg(tileView, "getTileSpec");
        if (!(specObj instanceof String)) {
            return false;
        }
        String spec = (String) specObj;
        return "autobrightness".equals(spec)
                || "battery".equals(spec)
                || "night".equals(spec)
                || "flashlight".equals(spec);
    }

    private static boolean isDefaultActiveColor(ModuleConfig config, boolean night, boolean brightnessRelative) {
        int raw;
        int defaultColor;
        if (brightnessRelative) {
            raw = night ? config.controlCenterTileActiveBrightDarkColor
                    : config.controlCenterTileActiveBrightLightColor;
            defaultColor = night ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR
                    : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR;
        } else {
            raw = night ? config.controlCenterTileActiveDarkColor
                    : config.controlCenterTileActiveLightColor;
            defaultColor = night ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR
                    : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR;
        }
        if (MonetColorResolver.isMonetColor(raw)) {
            return false;
        }
        return (raw & 0x00FFFFFF) == (defaultColor & 0x00FFFFFF);
    }

    private static boolean isDefaultMobileActiveColor(ModuleConfig config, boolean night) {
        int raw = night ? config.controlCenterTileActiveMobileDarkColor
                : config.controlCenterTileActiveMobileLightColor;
        if (MonetColorResolver.isMonetColor(raw)) {
            return false;
        }
        int defaultColor = night ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR
                : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR;
        return (raw & 0x00FFFFFF) == (defaultColor & 0x00FFFFFF);
    }

    private static int resolveMobileActiveColor(Context context, ModuleConfig config, boolean night) {
        int raw = night ? config.controlCenterTileActiveMobileDarkColor
                : config.controlCenterTileActiveMobileLightColor;
        int fallback = night ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR
                : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR;
        int rgb = MonetColorResolver.resolveRgb(context, raw, fallback);
        int opacityPercent = night
                ? config.controlCenterTileActiveDarkOpacityPercent
                : config.controlCenterTileActiveLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | rgb;
    }

    private static int applyActiveOpacity(int nativeColor, ModuleConfig config, boolean night) {
        int opacityPercent = night
                ? config.controlCenterTileActiveDarkOpacityPercent
                : config.controlCenterTileActiveLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | (nativeColor & 0x00FFFFFF);
    }

    private static int resolveActiveColor(Context context, ModuleConfig config, boolean night, boolean brightnessRelative) {
        int raw;
        int fallback;
        if (brightnessRelative) {
            raw = night ? config.controlCenterTileActiveBrightDarkColor
                    : config.controlCenterTileActiveBrightLightColor;
            fallback = night ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR
                    : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR;
        } else {
            raw = night ? config.controlCenterTileActiveDarkColor
                    : config.controlCenterTileActiveLightColor;
            fallback = night ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR
                    : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR;
        }
        int rgb = MonetColorResolver.resolveRgb(context, raw, fallback);
        int opacityPercent = night
                ? config.controlCenterTileActiveDarkOpacityPercent
                : config.controlCenterTileActiveLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | rgb;
    }
}
