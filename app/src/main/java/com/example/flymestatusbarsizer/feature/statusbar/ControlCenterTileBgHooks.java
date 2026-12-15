package com.example.flymestatusbarsizer.feature.statusbar;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Customizes background color and opacity for Flyme Control Center tiles,
 * large cards (Device Center, Connectivity, Media), square active tiles,
 * and brightness/volume slider tracks.
 */
public final class ControlCenterTileBgHooks {
    private static final String TAG = "ControlCenterTileBg";
    private static final String QS_TILE_VIEW_IMPL =
            "com.android.systemui.qs.tileimpl.QSTileViewImpl";
    private static final String SQUARE_QS_TILE_VIEW_IMPL =
            "com.flyme.systemui.qs.tileimpl.SquareQSTileViewImpl";
    private static final String FLYME_CUSTOM_QS_TILE_VIEW =
            "com.flyme.systemui.qs.tileimpl.FlymeCustomQSTileView";
    private static final String BRIGHTNESS_SLIDER_VIEW =
            "com.android.systemui.settings.brightness.BrightnessSliderView";
    private static final String MZ_QS_PANEL =
            "com.flyme.systemui.controlcenter.phone.MzQSPanel";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<View, Boolean> QS_TILE_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> CUSTOM_TILE_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> SLIDER_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> QS_PANELS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private ControlCenterTileBgHooks() {
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        installQsTileViewImpl(module, loader);
        installFlymeCustomQsTileView(module, loader);
        installBrightnessSliderView(module, loader);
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
                            if (!config.controlCenterTileActiveEnabled) {
                                return chain.proceed();
                            }
                            if (config.controlCenterTileActiveKeepSystemColor) {
                                Object nativeResult = chain.proceed();
                                if (nativeResult instanceof Integer) {
                                    return applyActiveOpacity((Integer) nativeResult, config, night);
                                }
                                return nativeResult;
                            }
                            return resolveActiveColor(config, night, isBrightnessRelativeTile(view));
                        }
                        if (state == 0 || state == 1 || state == 2) {
                            return resolveRegularColor(config, night);
                        }
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable error) {
            Log.w(TAG, "QSTileViewImpl hook unavailable", error);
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
                            return resolveRegularColor(config, isNightMode(context));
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
                        if (config.enabled && config.controlCenterTileBgEnabled
                                && config.controlCenterSliderBgEnabled) {
                            setSliderTrackColor(view, resolveRegularColor(config, isNightMode(context)));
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
                        if ("brightness_background".equals(key)) {
                            if (config.controlCenterSliderBgEnabled) {
                                return resolveRegularColor(config, night);
                            }
                        } else if ("connectivityWrapper".equals(key) || "media_wrapper".equals(key)) {
                            return resolveRegularColor(config, night);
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

        ArrayList<View> sliders;
        synchronized (SLIDER_VIEWS) {
            sliders = new ArrayList<>(SLIDER_VIEWS.keySet());
        }
        for (View slider : sliders) {
            if (slider != null) {
                applySliderTrackColor(slider, true);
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
            if (config.enabled && config.controlCenterTileBgEnabled && config.controlCenterSliderBgEnabled) {
                setSliderTrackColor(sliderView, resolveRegularColor(config, night));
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
            int regularColor = resolveRegularColor(config, night);
            Object connWrapper = ReflectUtils.getField(panel, "mConnectivityTilesWrapper");
            if (connWrapper instanceof View) {
                Drawable bg = ((View) connWrapper).getBackground();
                if (bg != null) {
                    bg.mutate().setTint(regularColor);
                    ((View) connWrapper).invalidate();
                }
            }
            if (config.controlCenterSliderBgEnabled) {
                Object bSlider = ReflectUtils.getField(panel, "mBrightnessView");
                if (bSlider instanceof View) {
                    setSliderTrackColor((View) bSlider, regularColor);
                }
                Object vSlider = ReflectUtils.getField(panel, "mVolumeView");
                if (vSlider instanceof View) {
                    setSliderTrackColor((View) vSlider, regularColor);
                }
            }
        } catch (Throwable error) {
            Log.w(TAG, "Failed to refresh MzQSPanel", error);
        }
    }

    private static boolean isNightMode(Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int resolveRegularColor(ModuleConfig config, boolean night) {
        int rgb = (night ? config.controlCenterTileBgDarkColor : config.controlCenterTileBgLightColor)
                & 0x00FFFFFF;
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

    private static int applyActiveOpacity(int nativeColor, ModuleConfig config, boolean night) {
        int opacityPercent = night
                ? config.controlCenterTileActiveDarkOpacityPercent
                : config.controlCenterTileActiveLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | (nativeColor & 0x00FFFFFF);
    }

    private static int resolveActiveColor(ModuleConfig config, boolean night, boolean brightnessRelative) {
        int rgb;
        if (brightnessRelative) {
            rgb = (night ? config.controlCenterTileActiveBrightDarkColor
                    : config.controlCenterTileActiveBrightLightColor) & 0x00FFFFFF;
        } else {
            rgb = (night ? config.controlCenterTileActiveDarkColor
                    : config.controlCenterTileActiveLightColor) & 0x00FFFFFF;
        }
        int opacityPercent = night
                ? config.controlCenterTileActiveDarkOpacityPercent
                : config.controlCenterTileActiveLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | rgb;
    }
}
